package vn.hcmus.uniflow.feature.learning

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.learning.di.LearningContainer

@RunWith(AndroidJUnit4::class)
class LearningAcademicInstrumentedTest {
    @Test
    fun loadsOwnerCoursesBySemesterAndStopsAfterAccountSwitch() = runBlocking {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        val auth = FirebaseServices.auth
        val firestore = FirebaseServices.firestore
        val session = FirebaseServices.authRepository
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        fun createUser(): String {
            auth.signOut()
            return checkNotNull(await(auth.createUserWithEmailAndPassword(
                "${UUID.randomUUID()}@example.test",
                UUID.randomUUID().toString(),
            )).user).uid
        }

        fun container(uid: String) = LearningContainer(
            ownerUid = uid,
            cacheDir = context.cacheDir,
            academicRepository = AcademicCourseRepository(
                uid, FirebaseServices.courseRepository, FirebaseServices.semesterRepository,
            ),
            currentUid = session::currentUid,
        )

        try {
            val firstUid = createUser()
            val firstOwner = firestore.collection("users").document(firstUid)
            await(firstOwner.collection("semesters").document("s1").set(mapOf("label" to "Học kỳ 1")))
            await(firstOwner.collection("semesters").document("s2").set(mapOf("label" to "Học kỳ 2")))
            await(firstOwner.collection("courses").document("graph-theory").set(mapOf(
                "semesterId" to "s1", "courseName" to "Lý thuyết đồ thị", "courseCode" to "CS101",
            )))
            await(firstOwner.collection("courses").document("algorithms").set(mapOf(
                "semesterId" to "s2", "courseName" to "Giải thuật",
            )))

            val first = container(firstUid)
            withTimeout(20_000) {
                val semesters = first.provideGetSemestersUseCase()()
                    .first { it.getOrNull()?.size == 2 }.getOrThrow()
                assertEquals(setOf("Học kỳ 1", "Học kỳ 2"), semesters.map { it.name }.toSet())
                val firstTerm = first.provideGetCourseSummariesUseCase()("s1")
                    .first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow().single().course
                assertEquals("Lý thuyết đồ thị", firstTerm.title)
                assertEquals("CS101", firstTerm.code)
                val secondTerm = first.provideGetCourseSummariesUseCase()("s2")
                    .first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow().single().course
                assertEquals("algorithms", secondTerm.code)
            }

            val secondUid = createUser()
            val secondOwner = firestore.collection("users").document(secondUid)
            await(secondOwner.collection("semesters").document("s1").set(mapOf("label" to "Học kỳ riêng")))
            await(secondOwner.collection("courses").document("own-course").set(mapOf(
                "semesterId" to "s1", "courseName" to "Cơ sở dữ liệu", "courseCode" to "CS202",
            )))
            withTimeout(20_000) {
                assertTrue(first.provideGetSemestersUseCase()().first().isFailure)
                val second = container(secondUid)
                val summaries = second.provideGetCourseSummariesUseCase()("s1")
                    .first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow()
                assertEquals(listOf("own-course"), summaries.map { it.course.courseId })
            }
        } finally {
            auth.signOut()
        }
    }

    private fun <T> await(task: Task<T>): T = Tasks.await(task, 15, TimeUnit.SECONDS)
}
