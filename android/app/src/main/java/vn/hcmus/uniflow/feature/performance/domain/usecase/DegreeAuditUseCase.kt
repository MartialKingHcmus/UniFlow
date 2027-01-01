package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditSummary
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseEquivalence
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlockRule
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.model.UnknownRuleItem

/**
 * Constrained MRV Backtracking Degree Audit Engine (`18`).
 * - Consumes real [CourseAttempt] records only (never scenarios).
 * - Deduplicates retakes and [CourseEquivalence] groups so credits are never double-counted.
 * - Replaces naive greedy order-dependent allocation with fixed single-block assignment +
 *   MRV-block seed + bounded backtracking (`maxExpandedStates`, `maxTimeMs`).
 * - Separates verified rules from [BlockAuditStatus.UNKNOWN_RULE].
 */
class DegreeAuditUseCase {

    private data class CandidateSolution(
        val metCount: Int,
        val totalCreditsUsed: Int,
        val assignment: Map<String, String>
    )

    fun solveDegreeAudit(
        curriculum: CurriculumVersion?,
        courses: List<Course>,
        realAttempts: List<CourseAttempt>,
        totalRequiredCredits: Int = 138,
        externalUnknownRules: List<UnknownRuleItem> = emptyList(),
        manualOverrides: Map<String, String> = emptyMap(),
        maxExpandedStates: Int = 20_000,
        maxTimeMs: Long = 150L,
        nowEpochMs: Long = System.currentTimeMillis(),
        retakePolicyOverride: RetakePolicy? = null
    ): DegreeAuditReport {
        val activeCurriculum = curriculum ?: synthesizeDefaultCurriculum(courses, totalRequiredCredits)
        val effectiveRetakePolicy = retakePolicyOverride ?: activeCurriculum.retakePolicy
        val passedCourses = deduplicatePassedCourses(
            courses = courses,
            realAttempts = realAttempts,
            retakePolicy = effectiveRetakePolicy,
            equivalences = activeCurriculum.equivalences
        )
        val definiteBlocks = activeCurriculum.blocks.filter { !it.hasUnknownRule }
        val unknownBlocks = activeCurriculum.blocks.filter { it.hasUnknownRule }

        val eligibleBlocksByCode = passedCourses.associate { course ->
            val overrideBlockId = manualOverrides[course.code]
            val eligible = if (overrideBlockId != null) {
                definiteBlocks.filter { it.id == overrideBlockId }
            } else {
                definiteBlocks.filter { block -> isCourseEligibleForBlock(course, block) }
            }
            course.code to eligible
        }

        val fixedAssign = mutableMapOf<String, String>()
        val fixedEarned = definiteBlocks.associate { it.id to 0 }.toMutableMap()

        // 1) Assign unambiguous courses eligible for exactly 1 definite block (respecting strictCap)
        for (course in passedCourses) {
            val eligible = eligibleBlocksByCode[course.code].orEmpty()
            if (eligible.size == 1) {
                val block = eligible.first()
                val cur = fixedEarned[block.id] ?: 0
                if (!block.strictCap || cur < block.requiredCredits) {
                    fixedAssign[course.code] = block.id
                    fixedEarned[block.id] = cur + course.credits
                }
            }
        }

        // 2) Ambiguous courses (eligible in >=2 definite blocks) solved via MRV seed + bounded backtracking
        val ambiguous = passedCourses
            .filter { it.code !in fixedAssign && (eligibleBlocksByCode[it.code]?.size ?: 0) > 1 }
            .sortedBy { eligibleBlocksByCode[it.code]?.size ?: Int.MAX_VALUE }

        var best = runMrvGreedySeed(definiteBlocks, fixedAssign, fixedEarned, ambiguous, eligibleBlocksByCode)

        val startTimeNs = System.nanoTime()
        val deadlineNs = startTimeNs + maxTimeMs * 1_000_000L
        var expanded = 0
        var hitLimit = false

        val suffixCredits = IntArray(ambiguous.size + 1)
        for (i in ambiguous.indices.reversed()) {
            suffixCredits[i] = suffixCredits[i + 1] + ambiguous[i].credits
        }

        val workingEarned = fixedEarned.toMutableMap()
        val workingAssign = fixedAssign.toMutableMap()

        fun countMet(earned: Map<String, Int>): Int =
            definiteBlocks.count { (earned[it.id] ?: 0) >= it.requiredCredits }

        fun possibleMaxMet(earned: Map<String, Int>, remCredits: Int): Int {
            // optimistic upper bound: how many blocks can still reach requiredCredits with remCredits
            val deficits = definiteBlocks
                .filter { (earned[it.id] ?: 0) < it.requiredCredits }
                .map { it.requiredCredits - (earned[it.id] ?: 0) }
                .sorted()
            var met = countMet(earned)
            var budget = remCredits
            for (d in deficits) {
                if (budget >= d) {
                    budget -= d
                    met++
                } else break
            }
            return met
        }

        fun backtrack(idx: Int) {
            if (hitLimit) return
            expanded++
            if (expanded > maxExpandedStates || System.nanoTime() > deadlineNs) {
                hitLimit = true
                return
            }
            if (idx == ambiguous.size) {
                val met = countMet(workingEarned)
                val used = workingEarned.values.sum()
                if (met > best.metCount || (met == best.metCount && used > best.totalCreditsUsed)) {
                    best = CandidateSolution(met, used, workingAssign.toMap())
                }
                return
            }

            val remCredits = suffixCredits[idx]
            val currentUsed = workingEarned.values.sum()
            val maxPossibleMet = possibleMaxMet(workingEarned, remCredits)
            if (maxPossibleMet < best.metCount) return
            if (maxPossibleMet == best.metCount && currentUsed + remCredits < best.totalCreditsUsed) return

            val course = ambiguous[idx]
            val choices = eligibleBlocksByCode[course.code].orEmpty()
                .sortedBy { definiteBlocks.indexOf(it).let { _ -> eligibleBlocksByCode.count { (_, list) -> it in list } } }

            for (block in choices) {
                val cur = workingEarned[block.id] ?: 0
                if (block.strictCap && cur >= block.requiredCredits) continue
                workingEarned[block.id] = cur + course.credits
                workingAssign[course.code] = block.id
                backtrack(idx + 1)
                workingAssign.remove(course.code)
                workingEarned[block.id] = cur
            }
            // Option: leave course unmatched
            backtrack(idx + 1)
        }

        if (ambiguous.isNotEmpty()) {
            backtrack(0)
        }

        val allocationStatus = if (hitLimit) {
            AuditAllocationStatus.HEURISTIC_FALLBACK_BOUNDED
        } else {
            AuditAllocationStatus.OPTIMAL
        }

        val finalMap = mutableMapOf<String, String>()
        for (c in passedCourses) {
            finalMap[c.code] = best.assignment[c.code] ?: "UNMATCHED"
        }

        val summaries = mutableListOf<BlockAuditSummary>()
        for (b in definiteBlocks) {
            val assigned = passedCourses.filter { finalMap[it.code] == b.id }
            val earned = assigned.sumOf { it.credits }
            val status = if (earned >= b.requiredCredits) BlockAuditStatus.PASSED else BlockAuditStatus.NOT_MET
            val explain = if (status == BlockAuditStatus.PASSED) {
                "Đạt $earned/${b.requiredCredits} TC (${assigned.joinToString(", ") { it.code }})."
            } else {
                "Còn thiếu ${b.requiredCredits - earned} TC (đã tích lũy $earned/${b.requiredCredits} TC)."
            }
            summaries += BlockAuditSummary(
                blockId = b.id,
                blockName = b.name,
                earnedCredits = earned,
                requiredCredits = b.requiredCredits,
                status = status,
                assignedCourseCodes = assigned.map { it.code },
                explanation = explain
            )
        }

        val unknownList = externalUnknownRules.toMutableList()
        for (ub in unknownBlocks) {
            summaries += BlockAuditSummary(
                blockId = ub.id,
                blockName = ub.name,
                earnedCredits = 0,
                requiredCredits = ub.requiredCredits,
                status = BlockAuditStatus.UNKNOWN_RULE,
                assignedCourseCodes = emptyList(),
                explanation = "Quy chế khối '${ub.name}' chưa được xác minh chính thức."
            )
            unknownList += UnknownRuleItem(
                ruleId = ub.id,
                title = ub.name,
                reason = "Chưa có xác nhận quy chế tốt nghiệp cho khối ${ub.name}."
            )
        }

        val passedCodes = passedCourses.map { it.code }.toSet()
        val passedEquivGroups = passedCourses.map { codeToEquivGroup(it.code, activeCurriculum.equivalences) }.toSet()
        val missingMandatory = courses.filter { course ->
            course.isRequired &&
                course.code !in passedCodes &&
                codeToEquivGroup(course.code, activeCurriculum.equivalences) !in passedEquivGroups
        }

        return DegreeAuditReport(
            id = "audit_${nowEpochMs}",
            curriculumVersionId = activeCurriculum.id,
            allocationStatus = allocationStatus,
            maxExpandedStates = maxExpandedStates,
            maxTimeMs = maxTimeMs,
            allocationResult = finalMap,
            blockSummaries = summaries,
            unknownRules = unknownList.distinctBy { it.ruleId },
            missingMandatoryCourses = missingMandatory,
            totalEarnedCredits = passedCourses.sumOf { it.credits },
            totalRequiredCredits = totalRequiredCredits,
            computedAtEpochMs = nowEpochMs
        )
    }

    private fun runMrvGreedySeed(
        blocks: List<KnowledgeBlockRule>,
        fixedAssign: Map<String, String>,
        fixedEarned: Map<String, Int>,
        ambiguous: List<Course>,
        eligibleBlocksByCode: Map<String, List<KnowledgeBlockRule>>
    ): CandidateSolution {
        val earned = fixedEarned.toMutableMap()
        val assign = fixedAssign.toMutableMap()
        val remainingCourses = ambiguous.toMutableList()

        // Sort blocks by fewest ambiguous candidate courses (MRV)
        val sortedBlocks = blocks.sortedBy { block ->
            remainingCourses.count { c -> block in eligibleBlocksByCode[c.code].orEmpty() }
        }
        for (block in sortedBlocks) {
            val candidates = remainingCourses
                .filter { c -> block in eligibleBlocksByCode[c.code].orEmpty() }
                .sortedBy { eligibleBlocksByCode[it.code]?.size ?: Int.MAX_VALUE }
            for (course in candidates) {
                val cur = earned[block.id] ?: 0
                if (block.strictCap && cur >= block.requiredCredits) break
                assign[course.code] = block.id
                earned[block.id] = cur + course.credits
                remainingCourses.remove(course)
            }
        }
        val met = blocks.count { (earned[it.id] ?: 0) >= it.requiredCredits }
        return CandidateSolution(met, earned.values.sum(), assign)
    }

    private fun deduplicatePassedCourses(
        courses: List<Course>,
        realAttempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy,
        equivalences: List<CourseEquivalence>
    ): List<Course> {
        val courseById = courses.associateBy { it.id }
        val attemptsByCourseId = realAttempts.groupBy { it.courseId }
        val passedCourses = courses.filter { course ->
            val list = attemptsByCourseId[course.id].orEmpty()
            if (list.isEmpty()) return@filter false
            when (retakePolicy) {
                RetakePolicy.BEST -> list.any { (it.isPassed || it.status == CourseStatus.PASSED) && it.countsAsEarned }
                RetakePolicy.LATEST -> {
                    val latest = list.maxByOrNull { it.attemptNumber } ?: return@filter false
                    (latest.isPassed || latest.status == CourseStatus.PASSED) && latest.countsAsEarned
                }
            }
        }

        // Deduplicate equivalence groups so equivalent courses are counted only once
        val seenGroups = mutableSetOf<String>()
        val deduped = mutableListOf<Course>()
        for (c in passedCourses) {
            val group = codeToEquivGroup(c.code, equivalences)
            if (seenGroups.add(group)) {
                deduped += c
            }
        }
        return deduped
    }

    private fun codeToEquivGroup(code: String, equivalences: List<CourseEquivalence>): String {
        val norm = code.trim().uppercase()
        return equivalences.firstOrNull { eq ->
            eq.courseCodes.any { it.trim().uppercase() == norm }
        }?.equivalenceGroupId ?: norm
    }

    private fun isCourseEligibleForBlock(course: Course, block: KnowledgeBlockRule): Boolean {
        return if (block.eligibleCourseCodes.isNotEmpty()) {
            block.eligibleCourseCodes.any { it.equals(course.code, ignoreCase = true) }
        } else {
            course.knowledgeBlock == block.block
        }
    }

    private fun synthesizeDefaultCurriculum(courses: List<Course>, totalRequiredCredits: Int): CurriculumVersion {
        val blocks = KnowledgeBlock.entries.mapNotNull { block ->
            val blockCourses = courses.filter { it.knowledgeBlock == block }
            if (blockCourses.isEmpty()) return@mapNotNull null
            KnowledgeBlockRule(
                id = "blk_${block.name.lowercase()}",
                name = block.displayName,
                block = block,
                requiredCredits = blockCourses.sumOf { it.credits },
                strictCap = true,
                hasUnknownRule = false,
                eligibleCourseCodes = blockCourses.map { it.code }
            )
        }
        return CurriculumVersion(
            id = "synthesized_default",
            major = "Khung hiện tại",
            cohort = "",
            versionNumber = 1,
            blocks = blocks,
            items = courses
        )
    }
}
