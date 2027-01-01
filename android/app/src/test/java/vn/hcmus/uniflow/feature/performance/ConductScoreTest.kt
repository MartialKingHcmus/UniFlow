package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.ConductAuditWarningCode
import vn.hcmus.uniflow.feature.performance.domain.model.ConductClassification
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.RubricTemplateFactory
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeConductScoreUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceImageSizing
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductUiState
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel

class ConductScoreTest {

    private val computeUseCase = ComputeConductScoreUseCase()

    @Test
    fun `conduct classification matches HCMUS Dieu 18 5-tier thresholds`() {
        assertEquals(ConductClassification.EXCELLENT, ConductClassification.fromScore(90))
        assertEquals(ConductClassification.GOOD, ConductClassification.fromScore(85))
        assertEquals(ConductClassification.GOOD, ConductClassification.fromScore(80))
        assertEquals(ConductClassification.FAIR, ConductClassification.fromScore(70))
        assertEquals(ConductClassification.AVERAGE, ConductClassification.fromScore(69))
        assertEquals(ConductClassification.AVERAGE, ConductClassification.fromScore(65))
        assertEquals(ConductClassification.AVERAGE, ConductClassification.fromScore(50))
        assertEquals(ConductClassification.WEAK, ConductClassification.fromScore(49))
        assertEquals(ConductClassification.WEAK, ConductClassification.fromScore(34))
        assertEquals(ConductClassification.WEAK, ConductClassification.fromScore(0))
    }

    @Test
    fun `conduct record clamps total score to 0_100`() {
        val high = ConductRecord("1", "HK1", 40, 40, 40)
        assertEquals(100, high.totalScore)
        assertEquals(ConductClassification.EXCELLENT, high.classification)

        val low = ConductRecord("2", "HK2", -5, 0, 0)
        assertEquals(0, low.totalScore)
        assertEquals(ConductClassification.WEAK, low.classification)
    }

    @Test
    fun `hcmus ctsv rubric aligns 1962-HD-KHTN section order and 25-20-20-15-20 caps without changing ids`() = runBlocking {
        val ctsv = RubricTemplateFactory.hcmusCtsvRubric()
        assertEquals("rubric_hcmus_ctsv_v2", ctsv.id)
        assertEquals(100, ctsv.maxTotal)
        assertEquals(listOf("sec_2", "sec_1", "sec_3", "sec_4", "sec_5"), ctsv.sections.map { it.id })
        assertEquals(listOf(25, 20, 20, 15, 20), ctsv.sections.map { it.maxPoints })
        assertEquals(100, ctsv.sections.sumOf { it.maxPoints })
        assertTrue(ctsv.sections[0].title.contains("nội quy", ignoreCase = true))
        assertTrue(ctsv.sections[1].title.contains("học tập", ignoreCase = true))

        // Existing c1_1 (học tập) and c2_1 (nội quy) still map to sec_1 (cap 20) and sec_2 (cap 25).
        val scored = computeUseCase.compute(
            termId = "HK1",
            entries = listOf(
                ConductEntry("e1", "HK1", "c1_1", "Chuyên cần", points = 10.0),
                ConductEntry("e2", "HK1", "c2_1", "Nội quy", points = 15.0)
            ),
            rubric = ctsv
        )
        assertEquals(10, scored.sectionScores["sec_1"])
        assertEquals(15, scored.sectionScores["sec_2"])
        assertEquals(25, scored.selfAssessedScore)

        val repo = FakePerformanceRepository()
        val vm = ConductViewModel(repository = repo, dispatcher = Dispatchers.Unconfined)
        val initial = vm.uiState.first() as ConductUiState.Success
        assertEquals(RubricTemplateFactory.defaultHcmusRubric().id, initial.data.rubric.id)
        assertEquals(2, initial.data.availableRubrics.size)

        vm.selectRubric(ctsv.id)
        val switched = vm.uiState.first() as ConductUiState.Success
        assertEquals(ctsv.id, switched.data.rubric.id)
        assertEquals(listOf(25, 20, 20, 15, 20), switched.data.rubric.sections.map { it.maxPoints })
        vm.dispose()
    }

    @Test
    fun `multi-level ceiling caps 3x5 criterion to max 10 and caps section and total`() {
        val entries = listOf(
            ConductEntry("e1", "HK1", "c4_2", "Hiến máu đợt 1", activityRefId = "hm1", points = 5.0),
            ConductEntry("e2", "HK1", "c4_2", "Hiến máu đợt 2", activityRefId = "hm2", points = 5.0),
            ConductEntry("e3", "HK1", "c4_2", "Hiến máu đợt 3", activityRefId = "hm3", points = 5.0)
        )
        val result = computeUseCase.compute("HK1", entries)
        assertEquals(10, result.criterionScores["c4_2"])
        assertEquals(10, result.sectionScores["sec_4"])
        assertEquals(10, result.selfAssessedScore)
        assertNull(result.officialScore)
        assertTrue(result.warnings.any { it.code == ConductAuditWarningCode.CRITERION_OVERFLOW_CAPPED })
    }

    @Test
    fun `duplicate activityRefId under same criterion is ignored with warning`() {
        val entries = listOf(
            ConductEntry("e1", "HK1", "c3_1", "Mùa hè xanh", activityRefId = "tv5_mhx", points = 8.0),
            ConductEntry("e2", "HK1", "c3_1", "Mùa hè xanh (nộp lại)", activityRefId = "tv5_mhx", points = 8.0)
        )
        val result = computeUseCase.compute("HK1", entries)
        assertEquals(8, result.selfAssessedScore)
        assertEquals(1, result.validEntryCount)
        assertTrue(result.warnings.any { it.code == ConductAuditWarningCode.DUPLICATE_ACTIVITY_IGNORED })
    }

    @Test
    fun `negative and NaN points are ignored and official separates from self score`() {
        val entries = listOf(
            ConductEntry("e1", "HK1", "c1_1", "Chuyên cần", points = 10.0, isOfficial = false),
            ConductEntry("e_bad", "HK1", "c1_2", "Lỗi âm", points = -3.0, isOfficial = false),
            ConductEntry("e_nan", "HK1", "c1_2", "Lỗi NaN", points = Double.NaN, isOfficial = false),
            ConductEntry("e_off", "HK1", "c1_1", "Chuyên cần chính thức", points = 9.0, isOfficial = true)
        )
        val result = computeUseCase.compute("HK1", entries)
        assertEquals(10, result.selfAssessedScore)
        assertEquals(9, result.officialScore)
        assertEquals(2, result.warnings.count { it.code == ConductAuditWarningCode.INVALID_POINTS_IGNORED })
    }

    @Test
    fun `image scaling keeps aspect ratio within 1280px max dimension`() {
        val (w, h) = EvidenceImageSizing.computeScaledSize(4000, 3000, maxDim = 1280)
        assertEquals(1280, w)
        assertEquals(960, h)
    }

    @Test
    fun `missing evidence warning only fires for self entries without evidence`() {
        val ev = ConductEvidenceRef(localPath = "/tmp/e2.webp", fileName = "e2.webp", compressedBytes = 2048)
        val entries = listOf(
            ConductEntry("e1", "HK1", "c1_1", "Thiếu minh chứng", points = 5.0, isOfficial = false, evidence = null),
            ConductEntry("e2", "HK1", "c1_2", "Có minh chứng", points = 5.0, isOfficial = false, evidence = ev),
            ConductEntry("e3", "HK1", "c2_1", "Bản chính thức", points = 10.0, isOfficial = true, evidence = null)
        )
        val result = computeUseCase.compute("HK1", entries)
        val missingWarnings = result.warnings.filter { it.code == ConductAuditWarningCode.MISSING_EVIDENCE }
        assertEquals(1, missingWarnings.size)
        assertEquals("e1", missingWarnings.single().targetId)
    }
}
