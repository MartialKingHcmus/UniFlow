package vn.hcmus.uniflow.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Development-only fixtures. Root navigation does not wire these into production screens. */
class FakeCourseRepository(initial: List<CourseRef> = emptyList()) : CourseRepository {
    private val courses = MutableStateFlow(initial)
    override fun observeCourses(ownerUid: String): Flow<List<CourseRef>> = courses
    fun setCourses(value: List<CourseRef>) { courses.value = value }
}
class FakeSemesterRepository(initial: List<SemesterRef> = emptyList()) : SemesterRepository {
    private val semesters = MutableStateFlow(initial)
    override fun observeSemesters(ownerUid: String): Flow<List<SemesterRef>> = semesters
}
class FakeFileRepository(private val files: Map<String, DocumentRef> = emptyMap()) : FileRepository {
    override suspend fun get(documentId: String): DocumentRef? = files[documentId]
}
class FakeAvailabilityRepository(private val value: Availability = Availability(emptyList(), false, false)) : AvailabilityRepository {
    override suspend fun busyIntervals(uid: String, fromEpochMs: Long, toEpochMs: Long): Availability = value
}
class FakeProjectSummaryRepository(initial: List<ProjectSummary> = emptyList()) : ProjectSummaryRepository {
    private val projects = MutableStateFlow(initial)
    override fun observeProjects(uid: String): Flow<List<ProjectSummary>> = projects
}
class FakeAcademicSummaryRepository(private val value: AcademicSummary? = null) : AcademicSummaryRepository {
    override suspend fun getForOwner(uid: String): AcademicSummary? = value
}
class FakeLinkedEventRepository(initial: List<LinkedEvent> = emptyList()) : LinkedEventRepository {
    private val events = MutableStateFlow(initial)
    override fun observeEvents(uid: String): Flow<List<LinkedEvent>> = events
}
