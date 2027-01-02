package vn.hcmus.uniflow.core.firebase

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageReference
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class FirebaseStorageFoundationInstrumentedTest {
    private var testUser: FirebaseUser? = null
    private val documentId = UUID.randomUUID().toString()
    private val payload = "UniFlow Storage emulator fixture".toByteArray(Charsets.UTF_8)

    @Before
    fun createEmulatorAccount() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        testUser = checkNotNull(
            await(FirebaseServices.auth.createUserWithEmailAndPassword(
                "storage-sdk-$documentId@example.test",
                UUID.randomUUID().toString(),
            )).user,
        )
    }

    @After
    fun removeEmulatorAccount() {
        testUser?.let { user ->
            try {
                await(user.delete())
            } finally {
                FirebaseServices.auth.signOut()
            }
        }
    }

    @Test
    fun uploadsDownloadsAndDeletesPersonalDocumentThroughStorageSdk() {
        val user = checkNotNull(testUser)
        val reference = FirebaseServices.personalDocumentStorageReference(documentId, "fixture.txt")
        assertEquals("demo-uniflow.appspot.com", reference.bucket)
        assertEquals("/users/${user.uid}/documents/$documentId/fixture.txt", reference.path)
        assertSame(FirebaseApp.getInstance("uniflow-emulator"), reference.storage.app)

        await(reference.putBytes(payload))
        try {
            assertArrayEquals(payload, await(reference.getBytes(1024)))
            assertArrayEquals(payload, readFromStorageEmulator(reference, user))
        } finally {
            await(reference.delete())
        }
        assertStorageFailure(StorageException.ERROR_OBJECT_NOT_FOUND, reference.getBytes(1024))
    }

    @Test
    fun rejectsInvalidSegmentsAndReportsAnUnauthorizedSdkUpload() {
        val user = checkNotNull(testUser)
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseServices.personalDocumentStorageReference("nested/document", "fixture.txt")
        }
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseServices.personalDocumentStorageReference(documentId, "../fixture.txt")
        }

        val personal = FirebaseServices.personalDocumentStorageReference(documentId, "fixture.txt")
        // Exercise Rules directly with the same SDK instance and a different owner UID.
        val foreign = personal.root.child("users/other-${user.uid}/documents/$documentId/fixture.txt")
        assertStorageFailure(StorageException.ERROR_NOT_AUTHORIZED, foreign.putBytes(payload))
    }

    private fun readFromStorageEmulator(reference: StorageReference, user: FirebaseUser): ByteArray {
        val objectName = Uri.encode(reference.path.removePrefix("/"))
        val token = checkNotNull(await(user.getIdToken(false)).token)
        val url = URL("http://10.0.2.2:9199/v0/b/${reference.bucket}/o/$objectName?alt=media")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        connection.setRequestProperty("Authorization", "Bearer $token")
        return try {
            // Read the object written by the SDK at the exact emulator endpoint.
            assertEquals(HttpURLConnection.HTTP_OK, connection.responseCode)
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun assertStorageFailure(expectedCode: Int, task: Task<*>) {
        val failure = assertThrows(ExecutionException::class.java) { await(task) }
        val storageError = failure.cause as? StorageException
            ?: throw AssertionError("Expected an Android Storage SDK failure", failure)
        assertEquals(expectedCode, storageError.errorCode)
    }

    private fun <T> await(task: Task<T>): T = Tasks.await(task, 30, TimeUnit.SECONDS)
}
