package vn.hcmus.uniflow.core.model

/** Public cross-feature contracts. IDs are stable Firestore document IDs; times are UTC epoch milliseconds. */
data class CourseRef(val courseId: String, val semesterId: String, val name: String, val code: String? = null)
data class SemesterRef(val semesterId: String, val label: String)
data class DocumentRef(val documentId: String, val storagePath: String, val scope: FileScope)
enum class FileScope { PRIVATE, PROJECT }
enum class FileStatus { PENDING, READY, FAILED, DELETING }
data class BusyInterval(val startEpochMs: Long, val endEpochMs: Long) {
    init { require(startEpochMs < endEpochMs) }
}
data class Availability(val intervals: List<BusyInterval>, val complete: Boolean, val consented: Boolean)
data class ProjectSummary(val projectId: String, val title: String, val deadlineEpochMs: Long?)
data class AcademicSummary(
    val gpa: Double?,
    val gpaScale: Double?,
    val earnedCredits: Int?,
    val gpaCredits: Int?,
    val conductScore: Double?,
    val complete: Boolean
)
data class LinkedEvent(val sourceType: String, val sourceId: String, val atEpochMs: Long)
