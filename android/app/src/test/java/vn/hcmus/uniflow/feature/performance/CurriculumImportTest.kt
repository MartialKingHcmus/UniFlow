package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.ImportCurriculumUseCase

class CurriculumImportTest {

    private val useCase = ImportCurriculumUseCase()

    @Test
    fun `parses UTF-8 BOM and quoted commas in course name cleanly`() {
        val csv = "\uFEFF" + ImportCurriculumUseCase.SAMPLE_CSV_TEMPLATE
        val items = useCase.parseCsv(csv)

        assertEquals(6, items.size)
        val algo = items.first { it.courseCode == "CSC10004" }
        assertEquals("Cấu trúc dữ liệu, giải thuật", algo.courseName)
        assertEquals(listOf("CSC10002"), algo.prereqCodes)

        val mobile = items.first { it.courseCode == "CSC13009" }
        assertEquals(listOf("CSC10002", "CSC10006"), mobile.prereqCodes)
        assertFalse(mobile.isMandatory)

        val validation = useCase.validateDraft(items)
        assertTrue(validation.canCommit)
        assertTrue(validation.errors.isEmpty())
    }

    @Test
    fun `blocks commit when duplicate code or invalid credits exist`() {
        val rows = listOf(
            CurriculumDraftItem(2, "CSC10001", "NMLT", 4, KnowledgeBlock.FOUNDATION, true, 1),
            CurriculumDraftItem(3, "CSC10001", "NMLT Trùng", 4, KnowledgeBlock.FOUNDATION, true, 1),
            CurriculumDraftItem(4, "CSC10002", "KTLT", 0, KnowledgeBlock.FOUNDATION, true, 2)
        )

        val result = useCase.validateDraft(rows)
        assertFalse(result.canCommit)
        assertTrue(result.errors.any { it.code == "DUPLICATE_COURSE_CODE:CSC10001" })
        assertTrue(result.errors.any { it.code == "INVALID_CREDITS" })
    }

    @Test
    fun `detects prerequisite cycles with Kahn and treats unknown external prereqs as warnings`() {
        val cyclic = listOf(
            CurriculumDraftItem(2, "CSC101", "Môn A", 4, KnowledgeBlock.FOUNDATION, true, 1, listOf("CSC102")),
            CurriculumDraftItem(3, "CSC102", "Môn B", 4, KnowledgeBlock.FOUNDATION, true, 2, listOf("CSC101"))
        )
        val cyclicResult = useCase.validateDraft(cyclic)
        assertFalse(cyclicResult.canCommit)
        assertTrue(cyclicResult.errors.any { it.code == "PREREQUISITE_CYCLE_DETECTED" })

        val unknownRef = listOf(
            CurriculumDraftItem(2, "CSC13009", "Di động", 4, KnowledgeBlock.SPECIALIZED, true, 5, listOf("XYZ999"))
        )
        val warnResult = useCase.validateDraft(unknownRef)
        assertTrue(warnResult.canCommit)
        assertTrue(warnResult.warnings.any { it.code == "UNKNOWN_PREREQ_REF:XYZ999" })

        val version = useCase.buildCurriculumVersion(
            rows = unknownRef,
            major = "KTPM",
            cohort = "K24",
            versionNumber = 1,
            sourceType = CurriculumSourceType.CSV
        )
        assertEquals("KTPM", version.major)
        assertEquals(1, version.items.size)
        assertEquals(4, version.blocks.first().requiredCredits)
    }
}
