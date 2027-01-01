package vn.hcmus.uniflow.feature.performance.ui.roadmap

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.CurriculumAiExtractor
import vn.hcmus.uniflow.feature.performance.domain.usecase.ImportCurriculumUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.UnavailableCurriculumAiExtractor

@OptIn(ExperimentalCoroutinesApi::class)
class RoadmapViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val importUseCase: ImportCurriculumUseCase = ImportCurriculumUseCase(),
    private val aiExtractor: CurriculumAiExtractor = UnavailableCurriculumAiExtractor()
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val selectedBlock = MutableStateFlow<KnowledgeBlock?>(null)
    private val requiredFilter = MutableStateFlow(RequiredFilter.ALL)
    private val importDraft = MutableStateFlow<CurriculumImportDraftState?>(null)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val validationError = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<RoadmapUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeCourses(),
                repository.observeCourseAttempts(),
                repository.observeCurriculumVersions(),
                combine(selectedBlock, requiredFilter) { b, r -> b to r },
                combine(importDraft, feedbackMessage, validationError) { d, f, e -> Triple(d, f, e) }
            ) { courses, attempts, versions, (block, reqFilter), (draft, feedback, error) ->
                if (courses.isEmpty() && draft == null) {
                    RoadmapUiState.Empty("Chưa có môn học nào trong khung chương trình đào tạo.")
                } else {
                    val statusByCourse = resolveStatuses(courses, attempts)
                    val passedCredits = courses
                        .filter { statusByCourse[it.id] == CourseStatus.PASSED }
                        .sumOf { it.credits }

                    val filtered = courses.filter { course ->
                        val blockOk = block == null || course.knowledgeBlock == block
                        val reqOk = when (reqFilter) {
                            RequiredFilter.ALL -> true
                            RequiredFilter.REQUIRED -> course.isRequired
                            RequiredFilter.ELECTIVE -> !course.isRequired
                        }
                        blockOk && reqOk
                    }

                    val items = filtered.map { course ->
                        RoadmapCourseItem(
                            course = course,
                            status = statusByCourse[course.id] ?: CourseStatus.PLANNED
                        )
                    }

                    RoadmapUiState.Success(
                        RoadmapContent(
                            groupedBySemester = items.groupBy { it.course.semesterNumber }.toSortedMap(),
                            selectedBlock = block,
                            requiredFilter = reqFilter,
                            totalCredits = courses.sumOf { it.credits },
                            passedCredits = passedCredits,
                            curriculumVersions = versions,
                            importDraft = draft,
                            feedbackMessage = feedback,
                            validationError = error
                        )
                    )
                }
            }.catch { emit(RoadmapUiState.Error(it.message ?: "Không thể tải lộ trình đào tạo.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, RoadmapUiState.Loading)

    fun resolveStatuses(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Map<String, CourseStatus> {
        val grouped = attempts.groupBy { it.courseId }
        return courses.associate { course ->
            val courseAttempts = grouped[course.id].orEmpty()
            val status = when {
                courseAttempts.any { it.isPassed || it.status == CourseStatus.PASSED } -> CourseStatus.PASSED
                courseAttempts.any { it.status == CourseStatus.STUDYING } -> CourseStatus.STUDYING
                courseAttempts.any { it.status == CourseStatus.FAILED } -> CourseStatus.FAILED
                else -> CourseStatus.PLANNED
            }
            course.id to status
        }
    }

    fun selectBlock(block: KnowledgeBlock?) {
        selectedBlock.value = block
    }

    fun selectRequiredFilter(filter: RequiredFilter) {
        requiredFilter.value = filter
    }

    fun loadSampleCsvDraft() {
        importCsvContent(ImportCurriculumUseCase.SAMPLE_CSV_TEMPLATE, "CSV mẫu HCMUS")
    }

    fun importCsvContent(rawCsv: String, sourceLabel: String) {
        validationError.value = null
        val rows = importUseCase.parseCsv(rawCsv)
        val validation = importUseCase.validateDraft(rows)
        importDraft.value = CurriculumImportDraftState(
            items = rows,
            validation = validation,
            sourceType = CurriculumSourceType.CSV,
            sourceLabel = sourceLabel
        )
    }

    fun importBinaryDocumentViaAi(fileName: String, mimeType: String, bytes: ByteArray) {
        validationError.value = null
        val sourceType = if (mimeType.contains("pdf", ignoreCase = true)) {
            CurriculumSourceType.PDF
        } else {
            CurriculumSourceType.IMAGE
        }
        scope.launch {
            val result = aiExtractor.extractFromDocument(fileName, mimeType, bytes)
            result.onSuccess { extracted ->
                val validation = importUseCase.validateDraft(extracted.items)
                importDraft.value = CurriculumImportDraftState(
                    items = extracted.items,
                    validation = validation,
                    sourceType = sourceType,
                    sourceLabel = fileName
                )
            }.onFailure { err ->
                validationError.value = err.message
                    ?: "Không thể trích xuất tự động. Hãy dùng CSV mẫu hoặc nhập thủ công."
            }
        }
    }

    fun updateDraftRow(index: Int, updated: CurriculumDraftItem) {
        val current = importDraft.value ?: return
        val nextItems = current.items.toMutableList()
        if (index in nextItems.indices) {
            nextItems[index] = updated
            importDraft.value = current.copy(
                items = nextItems,
                validation = importUseCase.validateDraft(nextItems)
            )
        }
    }

    fun removeDraftRow(index: Int) {
        val current = importDraft.value ?: return
        val nextItems = current.items.toMutableList()
        if (index in nextItems.indices) {
            nextItems.removeAt(index)
            importDraft.value = current.copy(
                items = nextItems,
                validation = importUseCase.validateDraft(nextItems)
            )
        }
    }

    fun dismissImportDraft() {
        importDraft.value = null
    }

    fun commitImportDraft(major: String, cohort: String) {
        val current = importDraft.value ?: return
        if (!current.validation.canCommit) {
            validationError.value = current.validation.errors.firstOrNull()?.message
                ?: "Vui lòng sửa các dòng lỗi trước khi lưu."
            return
        }
        val existingMaxVersion = (uiState.value as? RoadmapUiState.Success)
            ?.data?.curriculumVersions?.maxOfOrNull { it.versionNumber } ?: 0

        validationError.value = null
        scope.launch {
            runCatching {
                val baseVersion = importUseCase.buildCurriculumVersion(
                    rows = current.items,
                    major = major,
                    cohort = cohort,
                    versionNumber = existingMaxVersion + 1,
                    sourceType = current.sourceType
                )
                val version = baseVersion.copy(
                    id = "cv_v${baseVersion.versionNumber}_${baseVersion.confirmedAtEpochMs}"
                )
                repository.saveCurriculumVersion(version, replaceCourses = true)
                version
            }.onSuccess { version ->
                importDraft.value = null
                feedbackMessage.value = "Đã lưu CTĐT ${version.major} ${version.cohort} (v${version.versionNumber}, ${version.items.size} môn)."
            }.onFailure { err ->
                validationError.value = err.message ?: "Không thể lưu chương trình đào tạo lên Firestore."
            }
        }
    }

    fun addCourse(
        codeText: String,
        nameText: String,
        creditsText: String,
        semesterNumberText: String,
        isRequired: Boolean,
        knowledgeBlock: KnowledgeBlock
    ) {
        val code = codeText.trim().uppercase()
        val name = nameText.trim()
        val credits = creditsText.trim().toIntOrNull()
        val semNum = semesterNumberText.trim().toIntOrNull()

        if (code.isEmpty() || name.isEmpty()) {
            validationError.value = "Vui lòng nhập đầy đủ mã môn và tên môn."
            return
        }
        if (credits == null || credits !in 1..20) {
            validationError.value = "Số tín chỉ phải là số nguyên từ 1 đến 20."
            return
        }
        if (semNum == null || semNum !in 1..12) {
            validationError.value = "Học kỳ phải từ 1 đến 12."
            return
        }

        validationError.value = null
        scope.launch {
            val canonicalId = runCatching { CourseIdPolicy.canonicalCourseId(code) }
                .getOrElse { err ->
                    validationError.value = err.message ?: "Mã môn học không hợp lệ."
                    return@launch
                }
            runCatching {
                repository.addCourse(
                    Course(
                        id = canonicalId,
                        code = code,
                        name = name,
                        credits = credits,
                        semester = "HK$semNum",
                        semesterNumber = semNum,
                        isRequired = isRequired,
                        knowledgeBlock = knowledgeBlock
                    )
                )
            }.onSuccess { added ->
                if (added) {
                    feedbackMessage.value = "Đã thêm môn $code vào lộ trình kỳ $semNum."
                } else {
                    validationError.value = "Mã môn $code đã tồn tại trong chương trình."
                }
            }.onFailure { err ->
                validationError.value = err.message ?: "Không thể lưu môn học lên Firestore."
            }
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun clearValidationError() {
        validationError.value = null
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun dispose() {
        scope.cancel()
    }
}
