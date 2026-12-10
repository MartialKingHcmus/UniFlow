package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.domain.model.ConductClassification
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord

class ConductScoreTest {

    @Test
    fun `conduct classification matches university thresholds`() {
        assertEquals(ConductClassification.EXCELLENT, ConductClassification.fromScore(90))
        assertEquals(ConductClassification.GOOD, ConductClassification.fromScore(85))
        assertEquals(ConductClassification.FAIR, ConductClassification.fromScore(70))
        assertEquals(ConductClassification.AVERAGE, ConductClassification.fromScore(50))
        assertEquals(ConductClassification.BELOW_AVERAGE, ConductClassification.fromScore(49))
    }

    @Test
    fun `conduct record clamps total score to 0_100`() {
        val high = ConductRecord("1", "HK1", 40, 40, 40)
        assertEquals(100, high.totalScore)
        assertEquals(ConductClassification.EXCELLENT, high.classification)

        val low = ConductRecord("2", "HK2", -5, 0, 0)
        assertEquals(0, low.totalScore)
        assertEquals(ConductClassification.BELOW_AVERAGE, low.classification)
    }
}
