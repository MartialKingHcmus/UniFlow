package vn.hcmus.uniflow.feature.performance.data.mapper

import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditSummary
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CourseEquivalence
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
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
 * Pure Kotlin Firestore mappers for TV4 (`16`–`20`), keeping compatibility with
 * shared cross-feature contracts (`courseName`, `semesterId` on `courses`; `label` on `semesters`).
 */
object FirestorePerformanceMapper {

    fun courseToMap(course: Course): Map<String, Any> = mapOf(
        "code" to course.code.trim().uppercase(),
        "name" to course.name.trim(),
        "courseName" to course.name.trim(), // required by core/firebase/FirestoreCourseRepository
        "credits" to course.credits,
        "semester" to course.semester.trim(),
        "semesterId" to course.semester.trim(), // required by core/firebase/FirestoreCourseRepository
        "semesterNumber" to course.semesterNumber,
        "isRequired" to course.isRequired,
        "knowledgeBlock" to course.knowledgeBlock.name,
        "prereqCodes" to course.prereqCodes
    )

    fun semesterToMap(semesterId: String, semesterNumber: Int): Map<String, Any> = mapOf(
        "label" to semesterId.replace('_', ' '),
        "order" to semesterNumber
    )

    fun mapCourse(id: String, data: Map<String, Any?>?): Course? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val name = ((map["name"] as? String) ?: (map["courseName"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val code = ((map["code"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: cleanId).uppercase()
        val credits = (map["credits"] as? Number)?.toInt()?.takeIf { it > 0 } ?: 4
        val semester = ((map["semesterId"] as? String) ?: (map["semester"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: "HK1"
        val semesterNumber = (map["semesterNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val isRequired = (map["isRequired"] as? Boolean) ?: true
        val blockName = (map["knowledgeBlock"] as? String)?.trim()
        val block = KnowledgeBlock.entries.firstOrNull { it.name == blockName } ?: KnowledgeBlock.FOUNDATION
        val prereqs = (map["prereqCodes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        return Course(
            id = cleanId,
            code = code,
            name = name,
            credits = credits,
            semester = semester,
            semesterNumber = semesterNumber,
            isRequired = isRequired,
            knowledgeBlock = block,
            prereqCodes = prereqs
        )
    }

    fun attemptToMap(attempt: CourseAttempt): Map<String, Any?> = mapOf(
        "userId" to attempt.userId,
        "courseId" to attempt.courseId,
        "score10" to attempt.score10,
        "score4" to attempt.score4,
        "letterGrade" to attempt.letterGrade,
        "isPassed" to attempt.isPassed,
        "countsTowardGpa" to attempt.countsTowardGpa,
        "countsAsEarned" to attempt.countsAsEarned,
        "attemptNumber" to attempt.attemptNumber,
        "status" to attempt.status.name,
        "assessments" to attempt.assessments.map { item ->
            mapOf(
                "name" to item.name,
                "weightPercent" to item.weightPercent,
                "score10" to item.score10
            )
        }
    )

    fun mapAttempt(id: String, uid: String, data: Map<String, Any?>?): CourseAttempt? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val courseId = (map["courseId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val score10 = (map["score10"] as? Number)?.toDouble()
        val score4 = (map["score4"] as? Number)?.toDouble()
        val letter = (map["letterGrade"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val isPassed = (map["isPassed"] as? Boolean) ?: false
        val countsGpa = (map["countsTowardGpa"] as? Boolean) ?: (score4 != null || score10 != null)
        val countsEarned = (map["countsAsEarned"] as? Boolean) ?: true
        val attemptNum = (map["attemptNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val rawStatus = (map["status"] as? String)?.trim()
        val status = CourseStatus.entries.firstOrNull { it.name == rawStatus } ?: when {
            isPassed -> CourseStatus.PASSED
            score10 != null -> CourseStatus.FAILED
            else -> CourseStatus.PLANNED
        }
        val rawAssessments = (map["assessments"] as? List<*>) ?: emptyList<Any?>()
        val assessments = rawAssessments.mapNotNull { entry ->
            val aMap = entry as? Map<*, *> ?: return@mapNotNull null
            val name = (aMap["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val weight = (aMap["weightPercent"] as? Number)?.toDouble() ?: return@mapNotNull null
            val score = (aMap["score10"] as? Number)?.toDouble()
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
            assessments = assessments
        )
    }

    fun scenarioToMap(scenario: GpaScenario): Map<String, Any?> = mapOf(
        "name" to scenario.name,
        "courseScoreOverrides4" to scenario.courseScoreOverrides4,
        "simulatedGpa" to scenario.simulatedGpa,
        "createdAtEpochMs" to scenario.createdAtEpochMs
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
            createdAtEpochMs = (map["createdAtEpochMs"] as? Number)?.toLong() ?: 0L
        )
    }

    fun policyToMap(policy: GradingPolicy): Map<String, Any> = mapOf(
        "retakePolicy" to policy.retakePolicy.name,
        "verifiedWithUniversity" to policy.verifiedWithUniversity
    )

    fun mapPolicy(id: String, data: Map<String, Any?>?): GradingPolicy {
        if (data == null) return GradingPolicy(id = id)
        val rawRetake = (data["retakePolicy"] as? String)?.trim()
        val policy = RetakePolicy.entries.firstOrNull { it.name == rawRetake } ?: RetakePolicy.BEST
        val verified = (data["verifiedWithUniversity"] as? Boolean) ?: false
        return GradingPolicy(id = id, retakePolicy = policy, verifiedWithUniversity = verified)
    }

    fun goalToMap(goal: GraduationGoal): Map<String, Any> = mapOf(
        "classification" to goal.classification.name,
        "targetGpa" to goal.targetGpa,
        "totalRequiredCredits" to goal.totalRequiredCredits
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
    ): Map<String, Any?> = mapOf(
        "semesterCode" to record.semesterCode,
        "studyScore" to record.studyScore,
        "communityScore" to record.communityScore,
        "movementScore" to record.movementScore,
        "rubricId" to rubricId,
        "selfAssessedScore" to record.totalScore,
        "officialScore" to officialScore,
        "maxTotal" to maxTotal,
        "version" to version
    )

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
        "major" to version.major,
        "cohort" to version.cohort,
        "versionNumber" to version.versionNumber,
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
        "confirmedAtEpochMs" to version.confirmedAtEpochMs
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
            val cId = (typedMap["id"] as? String) ?: (typedMap["code"] as? String) ?: return@mapNotNull null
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
            confirmedAtEpochMs = (map["confirmedAtEpochMs"] as? Number)?.toLong() ?: 0L
        )
    }

    fun degreeAuditToMap(report: DegreeAuditReport): Map<String, Any?> = mapOf(
        "curriculumVersionId" to report.curriculumVersionId,
        "algorithmVersion" to report.algorithmVersion,
        "allocationStatus" to report.allocationStatus.name,
        "maxExpandedStates" to report.maxExpandedStates,
        "maxTimeMs" to report.maxTimeMs,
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
        "totalEarnedCredits" to report.totalEarnedCredits,
        "totalRequiredCredits" to report.totalRequiredCredits,
        "computedAtEpochMs" to report.computedAtEpochMs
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
            val cId = (typedMap["id"] as? String) ?: (typedMap["code"] as? String) ?: return@mapNotNull null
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
            computedAtEpochMs = (map["computedAtEpochMs"] as? Number)?.toLong() ?: 0L
        )
    }

    fun reportVersionToMap(version: ReportVersion): Map<String, Any?> = mapOf(
        "title" to version.title,
        "semesterRange" to mapOf(
            "fromSemesterId" to version.fromSemester,
            "toSemesterId" to version.toSemester
        ),
        "fromSemester" to version.fromSemester,
        "toSemester" to version.toSemester,
        "includedSections" to version.includedSections.map { it.name },
        "includeSimulation" to version.includeSimulation,
        "chartSelections" to version.chartSelections.map { it.name },
        "commentary" to version.commentary,
        "missingDataSnapshot" to version.missingDataSnapshot.map { item ->
            mapOf("code" to item.code, "label" to item.label)
        },
        "pageCount" to version.pageCount,
        "versionNumber" to version.versionNumber,
        "createdAtEpochMs" to version.createdAtEpochMs
    )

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
            createdAtEpochMs = (map["createdAtEpochMs"] as? Number)?.toLong() ?: 0L
        )
    }

    fun conductEntryToMap(entry: ConductEntry): Map<String, Any?> = mapOf(
        "termId" to entry.termId,
        "criterionId" to entry.criterionId,
        "title" to entry.title,
        "activityRefId" to entry.activityRefId,
        "points" to entry.points,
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
        "createdAtEpochMs" to entry.createdAtEpochMs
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
            createdAtEpochMs = (map["createdAtEpochMs"] as? Number)?.toLong() ?: 0L
        )
    }
}
