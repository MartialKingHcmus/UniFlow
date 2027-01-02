package vn.hcmus.uniflow.feature.performance.data.mapper

import com.google.firebase.Timestamp
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditSummary
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseEquivalence
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradeScaleBand
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlockRule
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportMissingItem
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.model.RubricTemplateFactory
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

/**
 * Pure Kotlin Firestore mappers for TV4 (`16`–`20`).
 *
 * - Preserves 100% of PR #31 producer contracts:
 *   - Dual-reads `code` / legacy `courseCode`; writes both `code` and `courseCode`
 *     alongside `courseName` and `semesterId` (`core/firebase/FirestoreCourseRepository`).
 *   - Writes `courseAttempts` exclusively in canonical `SCHEMA_V2.md` §5 format and
 *     dual-reads legacy V1 documents.
 * - Matches all 6 TV4 V2 collection schemas enforced by PR #30 `firebase/firestore.rules`.
 */
object FirestorePerformanceMapper {

    fun courseToMap(course: Course): Map<String, Any> {
        val normalizedCode = CourseIdPolicy.normalizeCourseCode(course.code)
        val trimmedName = course.name.trim()
        val trimmedSemester = course.semester.trim()
        return mapOf(
            "code" to normalizedCode,
            "courseCode" to normalizedCode, // preserves legacy v0 seed contract
            "name" to trimmedName,
            "courseName" to trimmedName, // required by core/firebase/FirestoreCourseRepository
            "credits" to course.credits,
            "semester" to trimmedSemester,
            "semesterId" to trimmedSemester, // required by core/firebase/FirestoreCourseRepository
            "semesterNumber" to course.semesterNumber,
            "isRequired" to course.isRequired,
            "knowledgeBlock" to course.knowledgeBlock.name,
            "prereqCodes" to course.prereqCodes.map { CourseIdPolicy.normalizeCourseCode(it) }
                .filter { it.isNotEmpty() },
            "countsInGpa" to course.countsInGpa,
            "countsTowardEarnedCredits" to course.countsTowardEarnedCredits
        )
    }

    fun semesterToMap(semesterId: String, semesterNumber: Int): Map<String, Any> = mapOf(
        "label" to semesterId.trim().replace('_', ' '), // required by core/firebase/FirestoreSemesterRepository
        "order" to semesterNumber
    )

    fun mapCourse(id: String, data: Map<String, Any?>?): Course? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val name = ((map["name"] as? String) ?: (map["courseName"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rawCode = (map["code"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: (map["courseCode"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: cleanId
        val code = CourseIdPolicy.normalizeCourseCode(rawCode)
        val credits = (map["credits"] as? Number)?.toInt()?.takeIf { it > 0 } ?: 4
        val semester = ((map["semesterId"] as? String) ?: (map["semester"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: "HK1"
        val semesterNumber = (map["semesterNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val isRequired = (map["isRequired"] as? Boolean) ?: true
        val blockName = (map["knowledgeBlock"] as? String)?.trim()
        val block = KnowledgeBlock.entries.firstOrNull { it.name == blockName } ?: KnowledgeBlock.FOUNDATION
        val prereqs = (map["prereqCodes"] as? List<*>)?.mapNotNull { it as? String }
            ?.map { CourseIdPolicy.normalizeCourseCode(it) }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
        val countsInGpa = (map["countsInGpa"] as? Boolean) ?: true
        val countsTowardEarnedCredits = (map["countsTowardEarnedCredits"] as? Boolean) ?: true

        return Course(
            id = cleanId,
            code = code,
            name = name,
            credits = credits,
            semester = semester,
            semesterNumber = semesterNumber,
            isRequired = isRequired,
            knowledgeBlock = block,
            prereqCodes = prereqs,
            countsInGpa = countsInGpa,
            countsTowardEarnedCredits = countsTowardEarnedCredits
        )
    }

    /**
     * Writes canonical `SCHEMA_V2.md` §5 fields only (no legacy keys like `score10`, `score4`,
     * `countsTowardGpa`, `assessments`, `"STUDYING"`, `"PLANNED"`, `userId`, or `isPassed`).
     */
    fun attemptToMap(attempt: CourseAttempt): Map<String, Any?> {
        val canonicalStatus = when (attempt.status) {
            CourseStatus.PASSED -> "PASSED"
            CourseStatus.FAILED -> "FAILED"
            CourseStatus.STUDYING, CourseStatus.PLANNED -> "IN_PROGRESS"
        }
        return mapOf(
            "courseId" to attempt.courseId,
            "semesterId" to attempt.semesterId.trim(),
            "components" to attempt.assessments.map { item ->
                mapOf(
                    "name" to item.name,
                    "weight" to item.weightPercent,
                    "score" to item.score10
                )
            },
            "finalScore10" to attempt.score10,
            "grade4" to attempt.score4,
            "credits" to attempt.credits,
            "countsInGpa" to attempt.countsTowardGpa,
            "countsAsEarned" to attempt.countsAsEarned,
            "gpaEligible" to attempt.gpaEligible,
            "earnedCreditEligible" to attempt.earnedCreditEligible,
            "status" to canonicalStatus,
            "attemptNumber" to attempt.attemptNumber,
            "letterGrade" to attempt.letterGrade
        )
    }

    /**
     * Dual-reads both canonical `SCHEMA_V2.md` §5 documents and legacy V1 documents.
     */
    fun mapAttempt(id: String, uid: String, data: Map<String, Any?>?): CourseAttempt? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val courseId = (map["courseId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val semesterId = (map["semesterId"] as? String)?.trim().orEmpty()
        val credits = (map["credits"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val score10 = ((map["finalScore10"] as? Number) ?: (map["score10"] as? Number))?.toDouble()
        val score4 = ((map["grade4"] as? Number) ?: (map["score4"] as? Number))?.toDouble()
        val letter = (map["letterGrade"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val rawStatus = (map["status"] as? String)?.trim()?.uppercase()
        val legacyIsPassed = (map["isPassed"] as? Boolean) == true
        val status = when (rawStatus) {
            "PASSED" -> CourseStatus.PASSED
            "FAILED" -> CourseStatus.FAILED
            "IN_PROGRESS", "STUDYING" -> CourseStatus.STUDYING
            "PLANNED" -> CourseStatus.PLANNED
            else -> when {
                legacyIsPassed -> CourseStatus.PASSED
                score10 != null -> CourseStatus.FAILED
                else -> CourseStatus.STUDYING
            }
        }
        val isPassed = (status == CourseStatus.PASSED) || (legacyIsPassed && rawStatus == null)
        val countsGpa = (map["countsInGpa"] as? Boolean)
            ?: (map["countsTowardGpa"] as? Boolean)
            ?: (score4 != null || score10 != null)
        val countsEarned = (map["countsAsEarned"] as? Boolean) ?: isPassed
        val gpaEligible = (map["gpaEligible"] as? Boolean) ?: (countsGpa || (score10 == null && score4 == null))
        val earnedCreditEligible = (map["earnedCreditEligible"] as? Boolean)
            ?: (countsEarned || (!isPassed && status != CourseStatus.PASSED))
        val attemptNum = (map["attemptNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1

        val rawComponents = (map["components"] as? List<*>)
            ?: (map["assessments"] as? List<*>)
            ?: emptyList<Any?>()
        val assessments = rawComponents.mapNotNull { entry ->
            val aMap = entry as? Map<*, *> ?: return@mapNotNull null
            val name = (aMap["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val weight = ((aMap["weight"] as? Number) ?: (aMap["weightPercent"] as? Number))
                ?.toDouble() ?: return@mapNotNull null
            val score = ((aMap["score"] as? Number) ?: (aMap["score10"] as? Number))?.toDouble()
            AssessmentScore(name = name, weightPercent = weight, score10 = score)
        }

        return CourseAttempt(
            id = cleanId,
            userId = uid,
            courseId = courseId,
            score10 = score10,
            score4 = score4,
            letterGrade = letter,
            isPassed = isPassed,
            countsTowardGpa = countsGpa,
            countsAsEarned = countsEarned,
            attemptNumber = attemptNum,
            status = status,
            assessments = assessments,
            semesterId = semesterId,
            credits = credits,
            gpaEligible = gpaEligible,
            earnedCreditEligible = earnedCreditEligible
        )
    }

    fun scenarioToMap(scenario: GpaScenario): Map<String, Any?> = mapOf(
        "name" to scenario.name.trim(),
        "courseScoreOverrides4" to scenario.courseScoreOverrides4.mapValues { it.value.coerceIn(0.0, 4.0) },
        "simulatedGpa" to scenario.simulatedGpa?.coerceIn(0.0, 4.0),
        "createdAtEpochMs" to scenario.createdAtEpochMs.coerceAtLeast(0L)
    )

    fun mapScenario(id: String, data: Map<String, Any?>?): GpaScenario? {
        val map = data ?: return null
        val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rawOverrides = (map["courseScoreOverrides4"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
        val overrides = rawOverrides.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val num = (v as? Number)?.toDouble() ?: return@mapNotNull null
            key to num
        }.toMap()
        return GpaScenario(
            id = id,
            name = name,
            courseScoreOverrides4 = overrides,
            simulatedGpa = (map["simulatedGpa"] as? Number)?.toDouble(),
            createdAtEpochMs = readEpochMs(map, "createdAt", "createdAtEpochMs")
        )
    }

    /**
     * Writes strictly keys allowed by PR #30 `validGradingPolicy`:
     * `['scaleTable', 'retakePolicy', 'verifiedWithUniversity', 'updatedAt']`.
     */
    fun policyToMap(policy: GradingPolicy): Map<String, Any> = mapOf(
        "retakePolicy" to policy.retakePolicy.name,
        "verifiedWithUniversity" to policy.verifiedWithUniversity,
        "scaleTable" to policy.scaleTable.map { band ->
            mapOf(
                "minScore10" to band.minScore10,
                "score4" to band.score4,
                "letter" to band.letter,
                "isPassing" to band.isPassing
            )
        }
    )

    fun mapPolicy(id: String, data: Map<String, Any?>?): GradingPolicy {
        if (data == null) return GradingPolicy(id = id)
        val rawRetake = (data["retakePolicy"] as? String)?.trim()
        val policy = RetakePolicy.entries.firstOrNull { it.name == rawRetake } ?: RetakePolicy.BEST
        val verified = (data["verifiedWithUniversity"] as? Boolean) ?: false
        val parsedScale = (data["scaleTable"] as? List<*>)?.mapNotNull { raw ->
            val m = raw as? Map<*, *> ?: return@mapNotNull null
            val min10 = (m["minScore10"] as? Number)?.toDouble() ?: return@mapNotNull null
            val s4 = (m["score4"] as? Number)?.toDouble() ?: return@mapNotNull null
            val letter = (m["letter"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val passing = (m["isPassing"] as? Boolean) ?: (s4 >= 1.0)
            GradeScaleBand(minScore10 = min10, score4 = s4, letter = letter, isPassing = passing)
        }?.takeIf { it.isNotEmpty() } ?: GradingPolicy.defaultMoetScaleTable()
        return GradingPolicy(
            id = id,
            retakePolicy = policy,
            verifiedWithUniversity = verified,
            scaleTable = parsedScale
        )
    }

    fun goalToMap(goal: GraduationGoal): Map<String, Any> = mapOf(
        "classification" to goal.classification.name,
        "targetGpa" to goal.targetGpa.coerceIn(0.0, 4.0),
        "totalRequiredCredits" to goal.totalRequiredCredits.coerceAtLeast(1)
    )

    fun mapGoal(data: Map<String, Any?>?): GraduationGoal {
        if (data == null) return GraduationGoal()
        val clsName = (data["classification"] as? String)?.trim()
        val cls = GraduationClassification.entries.firstOrNull { it.name == clsName }
            ?: GraduationClassification.GOOD
        val targetGpa = (data["targetGpa"] as? Number)?.toDouble() ?: cls.minGpa
        val credits = (data["totalRequiredCredits"] as? Number)?.toInt()?.takeIf { it > 0 } ?: 138
        return GraduationGoal(classification = cls, targetGpa = targetGpa, totalRequiredCredits = credits)
    }

    fun conductToMap(
        record: ConductRecord,
        rubricId: String = RubricTemplateFactory.defaultHcmusRubric().id,
        officialScore: Int? = null,
        maxTotal: Int = 100,
        version: Int = 1
    ): Map<String, Any?> {
        val safeMax = maxTotal.coerceIn(1, 100)
        return mapOf(
            "semesterCode" to record.semesterCode.trim().ifEmpty { record.id },
            "studyScore" to record.studyScore.coerceIn(0, 100),
            "communityScore" to record.communityScore.coerceIn(0, 100),
            "movementScore" to record.movementScore.coerceIn(0, 100),
            "rubricId" to rubricId.trim().ifEmpty { RubricTemplateFactory.defaultHcmusRubric().id },
            "selfAssessedScore" to record.totalScore.coerceIn(0, safeMax),
            "officialScore" to officialScore?.coerceIn(0, safeMax),
            "maxTotal" to safeMax,
            "version" to version.coerceAtLeast(1)
        )
    }

    fun mapConduct(id: String, data: Map<String, Any?>?): ConductRecord? {
        val map = data ?: return null
        val sem = (map["semesterCode"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val study = (map["studyScore"] as? Number)?.toInt() ?: 0
        val community = (map["communityScore"] as? Number)?.toInt() ?: 0
        val movement = (map["movementScore"] as? Number)?.toInt() ?: 0
        return ConductRecord(
            id = id,
            semesterCode = sem,
            studyScore = study,
            communityScore = community,
            movementScore = movement
        )
    }

    fun curriculumVersionToMap(version: CurriculumVersion): Map<String, Any?> = mapOf(
        "major" to version.major.trim().ifEmpty { "Công nghệ thông tin" },
        "cohort" to version.cohort.trim().ifEmpty { "K24" },
        "versionNumber" to version.versionNumber.coerceAtLeast(1),
        "sourceFileId" to version.sourceFileId,
        "sourceType" to version.sourceType.name,
        "retakePolicy" to version.retakePolicy.name,
        "allowSplitCourseCredits" to version.allowSplitCourseCredits,
        "equivalences" to version.equivalences.map { eq ->
            mapOf("equivalenceGroupId" to eq.equivalenceGroupId, "courseCodes" to eq.courseCodes)
        },
        "blocks" to version.blocks.map { b ->
            mapOf(
                "id" to b.id,
                "name" to b.name,
                "block" to b.block.name,
                "requiredCredits" to b.requiredCredits,
                "strictCap" to b.strictCap,
                "hasUnknownRule" to b.hasUnknownRule,
                "eligibleCourseCodes" to b.eligibleCourseCodes
            )
        },
        "items" to version.items.map { c -> courseToMap(c) + ("id" to c.id) },
        "confirmedAtEpochMs" to version.confirmedAtEpochMs.coerceAtLeast(0L)
    )

    fun mapCurriculumVersion(id: String, data: Map<String, Any?>?): CurriculumVersion? {
        val map = data ?: return null
        val major = (map["major"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val cohort = (map["cohort"] as? String)?.trim().orEmpty()
        val versionNum = (map["versionNumber"] as? Number)?.toInt() ?: 1
        val sourceType = CurriculumSourceType.entries.firstOrNull {
            it.name == (map["sourceType"] as? String)
        } ?: CurriculumSourceType.CSV
        val retakePolicy = RetakePolicy.entries.firstOrNull {
            it.name == (map["retakePolicy"] as? String)
        } ?: RetakePolicy.BEST
        val allowSplit = (map["allowSplitCourseCredits"] as? Boolean) ?: false
        val eqs = ((map["equivalences"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val eqMap = raw as? Map<*, *> ?: return@mapNotNull null
            val gId = (eqMap["equivalenceGroupId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val codes = (eqMap["courseCodes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            CourseEquivalence(gId, codes)
        }
        val blocks = ((map["blocks"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val bMap = raw as? Map<*, *> ?: return@mapNotNull null
            val bId = (bMap["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val bName = (bMap["name"] as? String) ?: bId
            val block = KnowledgeBlock.entries.firstOrNull { it.name == (bMap["block"] as? String) }
                ?: KnowledgeBlock.FOUNDATION
            KnowledgeBlockRule(
                id = bId,
                name = bName,
                block = block,
                requiredCredits = (bMap["requiredCredits"] as? Number)?.toInt() ?: 0,
                strictCap = (bMap["strictCap"] as? Boolean) ?: true,
                hasUnknownRule = (bMap["hasUnknownRule"] as? Boolean) ?: false,
                eligibleCourseCodes = (bMap["eligibleCourseCodes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }
        val items = ((map["items"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val cMap = raw as? Map<*, *> ?: return@mapNotNull null
            val typedMap = cMap.entries.mapNotNull { (k, v) -> (k as? String)?.let { it to v } }.toMap()
            val cId = (typedMap["id"] as? String) ?: (typedMap["code"] as? String) ?: (typedMap["courseCode"] as? String)
                ?: return@mapNotNull null
            mapCourse(cId, typedMap)
        }
        return CurriculumVersion(
            id = id,
            major = major,
            cohort = cohort,
            versionNumber = versionNum,
            sourceFileId = map["sourceFileId"] as? String,
            sourceType = sourceType,
            retakePolicy = retakePolicy,
            allowSplitCourseCredits = allowSplit,
            equivalences = eqs,
            blocks = blocks,
            items = items,
            confirmedAtEpochMs = readEpochMs(map, "confirmedAt", "confirmedAtEpochMs")
        )
    }

    fun degreeAuditToMap(report: DegreeAuditReport): Map<String, Any?> = mapOf(
        "curriculumVersionId" to report.curriculumVersionId.trim().ifEmpty { "default_v1" },
        "algorithmVersion" to "constrained-mrv-v2",
        "allocationStatus" to report.allocationStatus.name,
        "maxExpandedStates" to report.maxExpandedStates.coerceAtLeast(1),
        "maxTimeMs" to report.maxTimeMs.coerceAtLeast(1L),
        "allocationResult" to report.allocationResult,
        "blockSummaries" to report.blockSummaries.map { b ->
            mapOf(
                "blockId" to b.blockId,
                "blockName" to b.blockName,
                "earnedCredits" to b.earnedCredits,
                "requiredCredits" to b.requiredCredits,
                "status" to b.status.name,
                "assignedCourseCodes" to b.assignedCourseCodes,
                "explanation" to b.explanation
            )
        },
        "unknownRules" to report.unknownRules.map { r ->
            mapOf(
                "ruleId" to r.ruleId,
                "title" to r.title,
                "reason" to r.reason
            )
        },
        "missingMandatoryCourses" to report.missingMandatoryCourses.map { c ->
            courseToMap(c) + ("id" to c.id)
        },
        "totalEarnedCredits" to report.totalEarnedCredits.coerceAtLeast(0),
        "totalRequiredCredits" to report.totalRequiredCredits.coerceAtLeast(0),
        "computedAtEpochMs" to report.computedAtEpochMs.coerceAtLeast(0L)
    )

    fun mapDegreeAudit(id: String, data: Map<String, Any?>?): DegreeAuditReport? {
        val map = data ?: return null
        val curriculumVersionId = (map["curriculumVersionId"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val allocationStatus = AuditAllocationStatus.entries.firstOrNull {
            it.name == (map["allocationStatus"] as? String)
        } ?: AuditAllocationStatus.OPTIMAL
        val rawAlloc = (map["allocationResult"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
        val allocationResult = rawAlloc.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val value = v as? String ?: return@mapNotNull null
            key to value
        }.toMap()
        val blockSummaries = ((map["blockSummaries"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val b = raw as? Map<*, *> ?: return@mapNotNull null
            val blockId = (b["blockId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val status = BlockAuditStatus.entries.firstOrNull { it.name == (b["status"] as? String) }
                ?: BlockAuditStatus.NOT_MET
            BlockAuditSummary(
                blockId = blockId,
                blockName = (b["blockName"] as? String) ?: blockId,
                earnedCredits = (b["earnedCredits"] as? Number)?.toInt() ?: 0,
                requiredCredits = (b["requiredCredits"] as? Number)?.toInt() ?: 0,
                status = status,
                assignedCourseCodes = (b["assignedCourseCodes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                explanation = (b["explanation"] as? String).orEmpty()
            )
        }
        val unknownRules = ((map["unknownRules"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val r = raw as? Map<*, *> ?: return@mapNotNull null
            val ruleId = (r["ruleId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            UnknownRuleItem(
                ruleId = ruleId,
                title = (r["title"] as? String) ?: ruleId,
                reason = (r["reason"] as? String).orEmpty()
            )
        }
        val missingCourses = ((map["missingMandatoryCourses"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val cMap = raw as? Map<*, *> ?: return@mapNotNull null
            val typedMap = cMap.entries.mapNotNull { (k, v) -> (k as? String)?.let { it to v } }.toMap()
            val cId = (typedMap["id"] as? String) ?: (typedMap["code"] as? String) ?: (typedMap["courseCode"] as? String)
                ?: return@mapNotNull null
            mapCourse(cId, typedMap)
        }
        return DegreeAuditReport(
            id = id,
            curriculumVersionId = curriculumVersionId,
            algorithmVersion = (map["algorithmVersion"] as? String)?.takeIf { it.isNotBlank() }
                ?: "constrained-mrv-v2",
            allocationStatus = allocationStatus,
            maxExpandedStates = (map["maxExpandedStates"] as? Number)?.toInt() ?: 20_000,
            maxTimeMs = (map["maxTimeMs"] as? Number)?.toLong() ?: 150L,
            allocationResult = allocationResult,
            blockSummaries = blockSummaries,
            unknownRules = unknownRules,
            missingMandatoryCourses = missingCourses,
            totalEarnedCredits = (map["totalEarnedCredits"] as? Number)?.toInt() ?: 0,
            totalRequiredCredits = (map["totalRequiredCredits"] as? Number)?.toInt() ?: 138,
            computedAtEpochMs = readEpochMs(map, "computedAt", "computedAtEpochMs")
        )
    }

    fun reportVersionToMap(version: ReportVersion): Map<String, Any?> {
        val fromSem = version.fromSemester.trim().ifEmpty { "ALL" }
        val toSem = version.toSemester.trim().ifEmpty { "ALL" }
        val safeSections = version.includedSections.map { it.name }.ifEmpty { listOf(ReportSectionKind.GPA_SUMMARY.name) }
        return mapOf(
            "title" to version.title.trim().ifEmpty { "Báo cáo học vụ v${version.versionNumber.coerceAtLeast(1)}" },
            "semesterRange" to mapOf(
                "fromSemesterId" to fromSem,
                "toSemesterId" to toSem
            ),
            "fromSemester" to fromSem,
            "toSemester" to toSem,
            "includedSections" to safeSections,
            "includeSimulation" to version.includeSimulation,
            "chartSelections" to version.chartSelections.map { it.name },
            "commentary" to version.commentary,
            "missingDataSnapshot" to version.missingDataSnapshot.map { item ->
                mapOf("code" to item.code, "label" to item.label)
            },
            "pageCount" to version.pageCount.coerceAtLeast(1),
            "versionNumber" to version.versionNumber.coerceAtLeast(1),
            "createdAtEpochMs" to version.createdAtEpochMs.coerceAtLeast(0L)
        )
    }

    fun mapReportVersion(id: String, data: Map<String, Any?>?): ReportVersion? {
        val map = data ?: return null
        val title = (map["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val sections = ((map["includedSections"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val name = raw as? String ?: return@mapNotNull null
            ReportSectionKind.entries.firstOrNull { it.name == name }
        }
        val charts = ((map["chartSelections"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val name = raw as? String ?: return@mapNotNull null
            ReportChartKind.entries.firstOrNull { it.name == name }
        }
        val missing = ((map["missingDataSnapshot"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { raw ->
            val m = raw as? Map<*, *> ?: return@mapNotNull null
            val code = (m["code"] as? String) ?: return@mapNotNull null
            val label = (m["label"] as? String) ?: code
            ReportMissingItem(code, label)
        }
        val rangeMap = map["semesterRange"] as? Map<*, *>
        val fromSem = (rangeMap?.get("fromSemesterId") as? String)
            ?: (map["fromSemester"] as? String)
            ?: ""
        val toSem = (rangeMap?.get("toSemesterId") as? String)
            ?: (map["toSemester"] as? String)
            ?: ""
        return ReportVersion(
            id = id,
            title = title,
            fromSemester = fromSem,
            toSemester = toSem,
            includedSections = sections,
            includeSimulation = (map["includeSimulation"] as? Boolean) ?: false,
            chartSelections = charts,
            commentary = (map["commentary"] as? String) ?: "",
            missingDataSnapshot = missing,
            pageCount = (map["pageCount"] as? Number)?.toInt() ?: 1,
            versionNumber = (map["versionNumber"] as? Number)?.toInt() ?: 1,
            createdAtEpochMs = readEpochMs(map, "createdAt", "createdAtEpochMs")
        )
    }

    fun conductEntryToMap(entry: ConductEntry): Map<String, Any?> = mapOf(
        "termId" to entry.termId,
        "criterionId" to entry.criterionId.trim(),
        "title" to entry.title.trim().ifEmpty { entry.criterionId.trim() },
        "activityRefId" to entry.activityRefId,
        "points" to if (entry.points.isFinite()) entry.points.coerceIn(0.0, 100.0) else 0.0,
        "isOfficial" to entry.isOfficial,
        "evidence" to entry.evidence?.let { ev ->
            mapOf(
                "localPath" to ev.localPath,
                "fileName" to ev.fileName,
                "compressedBytes" to ev.compressedBytes,
                "storagePath" to ev.storagePath,
                "hasTimestampMemo" to ev.hasTimestampMemo
            )
        },
        "createdAtEpochMs" to entry.createdAtEpochMs.coerceAtLeast(0L)
    )

    fun mapConductEntry(id: String, termId: String, data: Map<String, Any?>?): ConductEntry? {
        val map = data ?: return null
        val criterionId = (map["criterionId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val title = (map["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: criterionId
        val points = (map["points"] as? Number)?.toDouble() ?: return null
        val evMap = map["evidence"] as? Map<*, *>
        val evidence = evMap?.let { raw ->
            val fileName = (raw["fileName"] as? String) ?: return@let null
            ConductEvidenceRef(
                localPath = raw["localPath"] as? String,
                fileName = fileName,
                compressedBytes = (raw["compressedBytes"] as? Number)?.toInt() ?: 0,
                storagePath = raw["storagePath"] as? String,
                hasTimestampMemo = (raw["hasTimestampMemo"] as? Boolean) ?: false
            )
        }
        return ConductEntry(
            id = id,
            termId = (map["termId"] as? String)?.takeIf { it.isNotBlank() } ?: termId,
            criterionId = criterionId,
            title = title,
            activityRefId = map["activityRefId"] as? String,
            points = points,
            isOfficial = (map["isOfficial"] as? Boolean) ?: false,
            evidence = evidence,
            createdAtEpochMs = readEpochMs(map, "createdAt", "createdAtEpochMs")
        )
    }

    private fun readEpochMs(map: Map<String, Any?>, tsKey: String, epochKey: String): Long {
        val epoch = (map[epochKey] as? Number)?.toLong()
        if (epoch != null && epoch >= 0L) return epoch
        val ts = map[tsKey] as? Timestamp
        return ts?.toDate()?.time?.coerceAtLeast(0L) ?: 0L
    }
}
