package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumValidationResult
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DraftIssueSeverity
import vn.hcmus.uniflow.feature.performance.domain.model.DraftValidationIssue
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlockRule
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy

/**
 * Pure Kotlin CSV Curriculum Importer + Kahn Prerequisite Cycle Validator (`17`).
 * Schema: courseCode,courseName,credits,knowledgeBlock,isMandatory,recommendedTerm,prereqCodes,notes
 */
class ImportCurriculumUseCase {

    fun parseCsv(rawCsv: String): List<CurriculumDraftItem> {
        val cleaned = rawCsv.removePrefix("\uFEFF")
        val lines = splitLogicalCsvLines(cleaned)
        if (lines.isEmpty()) return emptyList()

        val rows = lines.map { parseCsvLine(it) }.filter { fields -> fields.any { it.isNotBlank() } }
        if (rows.isEmpty()) return emptyList()

        val firstCell = rows.first().firstOrNull()?.trim()?.lowercase().orEmpty()
        val hasHeader = firstCell == "coursecode" || firstCell == "code" || firstCell == "mamh"
        val dataRows = if (hasHeader) rows.drop(1) else rows

        return dataRows.mapIndexed { idx, cols ->
            val lineNumber = if (hasHeader) idx + 2 else idx + 1
            val code = cols.getOrNull(0)?.trim()?.uppercase().orEmpty()
            val name = cols.getOrNull(1)?.trim().orEmpty()
            val credits = cols.getOrNull(2)?.trim()?.toIntOrNull() ?: 0
            val block = parseKnowledgeBlock(cols.getOrNull(3))
            val isMandatory = parseBooleanFlag(cols.getOrNull(4), defaultValue = true)
            val term = cols.getOrNull(5)?.trim()?.toIntOrNull()?.coerceIn(1, 12) ?: 1
            val prereqs = cols.getOrNull(6)
                ?.split(';')
                ?.map { it.trim().uppercase() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            val notes = cols.getOrNull(7)?.trim().orEmpty()

            CurriculumDraftItem(
                rowIndex = lineNumber,
                courseCode = code,
                courseName = name,
                credits = credits,
                knowledgeBlock = block,
                isMandatory = isMandatory,
                recommendedTerm = term,
                prereqCodes = prereqs,
                notes = notes
            )
        }
    }

    fun validateDraft(rows: List<CurriculumDraftItem>): CurriculumValidationResult {
        if (rows.isEmpty()) {
            return CurriculumValidationResult(
                errors = listOf(
                    DraftValidationIssue(
                        rowIndex = -1,
                        code = "EMPTY_CURRICULUM",
                        message = "Chưa có dòng môn học nào để nhập.",
                        severity = DraftIssueSeverity.ERROR
                    )
                ),
                warnings = emptyList(),
                canCommit = false
            )
        }

        val errors = mutableListOf<DraftValidationIssue>()
        val warnings = mutableListOf<DraftValidationIssue>()
        val seenCodes = mutableSetOf<String>()
        val allCodes = rows.mapNotNull { it.courseCode.trim().uppercase().takeIf { c -> c.isNotEmpty() } }.toSet()

        for (item in rows) {
            val code = item.courseCode.trim().uppercase()
            if (code.isEmpty() || item.courseName.trim().isEmpty()) {
                errors += DraftValidationIssue(
                    rowIndex = item.rowIndex,
                    code = "MISSING_REQUIRED_FIELD",
                    message = "Dòng ${item.rowIndex}: Thiếu mã môn hoặc tên môn học.",
                    severity = DraftIssueSeverity.ERROR
                )
            }
            if (code.isNotEmpty() && !seenCodes.add(code)) {
                errors += DraftValidationIssue(
                    rowIndex = item.rowIndex,
                    code = "DUPLICATE_COURSE_CODE:$code",
                    message = "Dòng ${item.rowIndex}: Trùng mã môn $code.",
                    severity = DraftIssueSeverity.ERROR
                )
            }
            if (item.credits !in 1..20) {
                errors += DraftValidationIssue(
                    rowIndex = item.rowIndex,
                    code = "INVALID_CREDITS",
                    message = "Dòng ${item.rowIndex}: Số tín chỉ (${item.credits}) phải trong khoảng 1..20.",
                    severity = DraftIssueSeverity.ERROR
                )
            }
            if (item.knowledgeBlock == null) {
                warnings += DraftValidationIssue(
                    rowIndex = item.rowIndex,
                    code = "MISSING_BLOCK",
                    message = "Dòng ${item.rowIndex}: Chưa xác định khối kiến thức, mặc định Cơ sở ngành khi lưu.",
                    severity = DraftIssueSeverity.WARNING
                )
            }
            for (pre in item.prereqCodes) {
                val normPre = pre.trim().uppercase()
                if (normPre.isNotEmpty() && normPre !in allCodes) {
                    warnings += DraftValidationIssue(
                        rowIndex = item.rowIndex,
                        code = "UNKNOWN_PREREQ_REF:$normPre",
                        message = "Dòng ${item.rowIndex}: Môn tiên quyết $normPre chưa có trong tệp nguồn.",
                        severity = DraftIssueSeverity.WARNING
                    )
                }
            }
        }

        if (hasPrerequisiteCycle(rows)) {
            errors += DraftValidationIssue(
                rowIndex = -1,
                code = "PREREQUISITE_CYCLE_DETECTED",
                message = "Phát hiện vòng lặp phụ thuộc tiên quyết giữa các môn học.",
                severity = DraftIssueSeverity.ERROR
            )
        }

        return CurriculumValidationResult(
            errors = errors,
            warnings = warnings,
            canCommit = errors.isEmpty()
        )
    }

    /** Kahn's topological sort over internal prerequisite edges (prereq -> course). */
    fun hasPrerequisiteCycle(rows: List<CurriculumDraftItem>): Boolean {
        val nodes = rows.mapNotNull { it.courseCode.trim().uppercase().takeIf { c -> c.isNotEmpty() } }.distinct()
        if (nodes.isEmpty()) return false
        val nodeSet = nodes.toSet()
        val inDegree = nodes.associateWith { 0 }.toMutableMap()
        val adj = nodes.associateWith { mutableListOf<String>() }

        for (row in rows) {
            val target = row.courseCode.trim().uppercase()
            if (target !in nodeSet) continue
            for (pre in row.prereqCodes.distinct()) {
                val src = pre.trim().uppercase()
                if (src in nodeSet) {
                    if (src == target) return true
                    adj.getValue(src).add(target)
                    inDegree[target] = (inDegree[target] ?: 0) + 1
                }
            }
        }

        val queue = ArrayDeque<String>()
        for ((node, deg) in inDegree) {
            if (deg == 0) queue.addLast(node)
        }
        var visited = 0
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            visited++
            for (v in adj[u].orEmpty()) {
                val next = (inDegree[v] ?: 0) - 1
                inDegree[v] = next
                if (next == 0) queue.addLast(v)
            }
        }
        return visited < nodes.size
    }

    fun buildCurriculumVersion(
        rows: List<CurriculumDraftItem>,
        major: String,
        cohort: String,
        versionNumber: Int,
        sourceType: CurriculumSourceType,
        sourceFileId: String? = null,
        retakePolicy: RetakePolicy = RetakePolicy.BEST,
        confirmedAtEpochMs: Long = System.currentTimeMillis()
    ): CurriculumVersion {
        val validation = validateDraft(rows)
        require(validation.canCommit) {
            validation.errors.firstOrNull()?.message ?: "Chương trình đào tạo chưa hợp lệ."
        }

        val courses = rows.map { row ->
            val code = CourseIdPolicy.normalizeCourseCode(row.courseCode)
            val block = row.knowledgeBlock ?: KnowledgeBlock.FOUNDATION
            Course(
                id = CourseIdPolicy.canonicalCourseId(code),
                code = code,
                name = row.courseName.trim(),
                credits = row.credits,
                semester = "HK${row.recommendedTerm}",
                semesterNumber = row.recommendedTerm,
                isRequired = row.isMandatory,
                knowledgeBlock = block,
                prereqCodes = row.prereqCodes.map { CourseIdPolicy.normalizeCourseCode(it) }.filter { it.isNotEmpty() }
            )
        }

        val blockRules = KnowledgeBlock.entries.mapNotNull { block ->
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
            id = "cv_v$versionNumber",
            major = major.trim().ifEmpty { "Công nghệ thông tin" },
            cohort = cohort.trim().ifEmpty { "K24" },
            versionNumber = versionNumber,
            sourceFileId = sourceFileId,
            sourceType = sourceType,
            retakePolicy = retakePolicy,
            allowSplitCourseCredits = false,
            blocks = blockRules,
            items = courses,
            confirmedAtEpochMs = confirmedAtEpochMs
        )
    }

    private fun parseKnowledgeBlock(raw: String?): KnowledgeBlock? {
        val norm = raw?.trim()?.uppercase()?.replace(' ', '_') ?: return null
        if (norm.isEmpty()) return null
        return when (norm) {
            "GENERAL", "DAI_CUONG", "ĐẠI_CƯƠNG" -> KnowledgeBlock.GENERAL
            "FOUNDATION", "CO_SO_NGANH", "CƠ_SỞ_NGÀNH" -> KnowledgeBlock.FOUNDATION
            "SPECIALIZED", "CHUYEN_NGANH", "CHUYÊN_NGÀNH" -> KnowledgeBlock.SPECIALIZED
            "ELECTIVE", "TU_CHON", "TỰ_CHỌN" -> KnowledgeBlock.ELECTIVE
            "GRADUATION", "TOT_NGHIEP", "TỐT_NGHIỆP" -> KnowledgeBlock.GRADUATION
            else -> KnowledgeBlock.entries.firstOrNull { it.name == norm }
        }
    }

    private fun parseBooleanFlag(raw: String?, defaultValue: Boolean): Boolean {
        return when (raw?.trim()?.lowercase()) {
            "true", "1", "yes", "y", "bat_buoc", "bb" -> true
            "false", "0", "no", "n", "tu_chon", "tc" -> false
            else -> defaultValue
        }
    }

    private fun splitLogicalCsvLines(text: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        current.append("\"\"")
                        i++
                    } else {
                        inQuotes = !inQuotes
                        current.append(ch)
                    }
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        if (current.isNotEmpty()) result += current.toString()
        return result
    }

    private fun parseCsvLine(line: String): List<String> {
        val cells = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    cells += cur.toString()
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        cells += cur.toString()
        return cells
    }

    companion object {
        val SAMPLE_CSV_TEMPLATE = """
            courseCode,courseName,credits,knowledgeBlock,isMandatory,recommendedTerm,prereqCodes,notes
            CSC10001,Nhập môn lập trình,4,CO_SO_NGANH,true,1,,Môn nền tảng
            MTH10001,Vi tích phân 1,4,DAI_CUONG,true,1,,
            CSC10002,Kỹ thuật lập trình,4,CO_SO_NGANH,true,2,CSC10001,
            CSC10004,"Cấu trúc dữ liệu, giải thuật",4,CO_SO_NGANH,true,3,CSC10002,
            CSC10006,Cơ sở dữ liệu,4,CO_SO_NGANH,true,4,CSC10002,
            CSC13009,Phát triển ƯD di động,4,CHUYEN_NGANH,false,5,CSC10002;CSC10006,Kotlin & Compose
        """.trimIndent()
    }
}
