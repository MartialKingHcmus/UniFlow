package vn.hcmus.uniflow.core.model

import kotlinx.coroutines.flow.Flow

interface CourseRepository {
    fun observeCourses(ownerUid: String): Flow<List<CourseRef>>
}
interface SemesterRepository {
    fun observeSemesters(ownerUid: String): Flow<List<SemesterRef>>
}
interface FileRepository {
    suspend fun get(documentId: String): DocumentRef?
    // Upload, delete and retry need a confirmed metadata/rules contract before implementation.
}
interface AvailabilityRepository {
    suspend fun busyIntervals(uid: String, fromEpochMs: Long, toEpochMs: Long): Availability
}
interface ProjectSummaryRepository {
    fun observeProjects(uid: String): Flow<List<ProjectSummary>>
}
interface AcademicSummaryRepository {
    suspend fun getForOwner(uid: String): AcademicSummary?
}
interface LinkedEventRepository {
    fun observeEvents(uid: String): Flow<List<LinkedEvent>>
}
