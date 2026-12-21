package vn.hcmus.uniflow.feature.project

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.project.widget.visibleWidgetTask

class ProjectWidgetFilterTest {
    @Test fun onlyTodoTasksAppearEvenWithTheMineFilterOff() {
        for (status in listOf("IN_PROGRESS", "REVIEW", "DONE", "BLOCKED", null)) {
            assertFalse(visibleWidgetTask(status, false, "me", "me", null, emptySet()))
        }
        assertTrue(visibleWidgetTask("TODO", false, "me", "other", null, emptySet()))
    }

    @Test fun mineMatchesDirectAssignmentsOrTheCurrentSlotOccupant() {
        assertTrue(visibleWidgetTask("TODO", true, "me", "me", null, emptySet()))
        assertFalse(visibleWidgetTask("TODO", true, "me", null, null, emptySet()))
        assertTrue(visibleWidgetTask("TODO", true, "me", null, "my-slot", setOf("my-slot")))
        assertFalse(visibleWidgetTask("TODO", true, "me", "me", "other-slot", setOf("my-slot")))
    }
}
