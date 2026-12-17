package vn.hcmus.uniflow.feature.project

import org.junit.Assert.*
import org.junit.Test
import vn.hcmus.uniflow.feature.project.domain.*

class ProjectProgressTest {
    @Test fun emptyProgressIsUnknown() { assertNull(progress(emptyList(), 100).percent) }
    @Test fun overdueIsIndependentOfKanbanStatusAndExcludesCompletedTasks() {
        val tasks = listOf(
            ProjectTask(status = TaskStatus.DONE, dueAt = 50),
            ProjectTask(status = TaskStatus.BLOCKED, dueAt = 50),
            ProjectTask(status = TaskStatus.REVIEW, dueAt = 100),
            ProjectTask(status = TaskStatus.TODO, dueAt = null)
        )
        val result = progress(tasks, 100)
        assertEquals(25, result.percent)
        assertEquals(1, result.overdue)
        assertFalse(tasks[2].isOverdue(100))
    }
    @Test fun reopeningCompletedTaskRemovesItFromCompletedCount() {
        val done = ProjectTask(status = TaskStatus.DONE, dueAt = 50)
        assertEquals(100, progress(listOf(done), 100).percent)
        assertEquals(0, progress(listOf(done.copy(status = TaskStatus.IN_PROGRESS)), 100).percent)
        assertTrue(done.copy(status = TaskStatus.IN_PROGRESS).isOverdue(100))
    }
}
