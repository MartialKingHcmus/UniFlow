package vn.hcmus.uniflow.feature.learning.data.repository

import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageErrorCodes
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadRequest
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentParams

class LearningIsolationTest {
    @get:Rule val cache = TemporaryFolder()
    private var uid: String? = "alice"
    private val files = FakeLearningFileRepository({ cache.root }, { uid.orEmpty() }, stepDelayMsProvider = { 0 })
    private val alice = DocumentRef("same", "users/alice/documents/same/original.txt", FileScope.PRIVATE)
    private val bob = alice.copy(storagePath = "users/bob/documents/same/original.txt")

    private fun request(ref: DocumentRef, text: String = "abc") = UploadRequest(
        ref.documentId, uid.orEmpty(), ref.storagePath, "notes.txt", "text/plain", text.length.toLong(),
    ) { text.byteInputStream() }

    @Test
    fun `only exact private paths are authorized for upload read and delete`() = runBlocking {
        assertTrue(files.upload(request(alice)).last() is UploadState.Success)
        val invalid = listOf(
            "projects/team/documents/same/original.txt", "unknown/file", bob.storagePath,
            "users/alice/documents/other/original.txt", "users/alice/documents/same/..",
            "users/alice/documents/same/a/b", "users/alice/documents/same/",
            "/users/alice/documents/same/original.txt", "users/alice/documents/same/a\\b",
        )
        for (path in invalid) {
            val denied = alice.copy(storagePath = path)
            val upload = files.upload(request(denied)).last() as UploadState.Failed
            assertEquals(StorageErrorCodes.PERMISSION_DENIED, upload.code)
            assertDenied(denied)
        }
        assertDenied(alice.copy(scope = FileScope.PROJECT))
        assertDenied(alice.copy(storagePath = "users/alice/documents/same/another.txt"))
        assertEquals("abc", files.download(alice).getOrThrow().readText())
    }

    private suspend fun assertDenied(ref: DocumentRef) {
        for (result in listOf(files.get(ref), files.download(ref), files.delete(ref))) {
            assertEquals(StorageErrorCodes.PERMISSION_DENIED, (result.exceptionOrNull() as StorageException).code)
        }
    }

    @Test
    fun `logout and login with same document id never expose or delete another accounts bytes`() = runBlocking {
        assertTrue(files.upload(request(alice, "private")).last() is UploadState.Success)
        val original = files.get(alice).getOrThrow().cachedFile!!
        uid = null
        assertTrue(files.download(alice).isFailure)
        assertTrue(files.delete(alice).isFailure)
        assertTrue(files.upload(request(alice)).last() is UploadState.Failed)
        uid = "bob"
        assertDenied(alice)
        assertTrue(files.get(bob).isFailure)
        assertTrue(files.upload(request(bob).copy(openInputStream = { null })).last() is UploadState.Failed)
        assertTrue(files.upload(request(bob, "second")).last() is UploadState.Success)
        val other = files.download(bob).getOrThrow()
        assertEquals("second", other.readText())
        assertTrue(original != other)
        assertTrue(files.delete(bob).isSuccess)
        assertFalse(other.exists())
        uid = "alice"
        assertEquals("private", files.download(alice).getOrThrow().readText())
    }

    @Test
    fun `switching Auth uid revokes old library and starts with independent metadata`() = runBlocking {
        val course = "course_csc13009"
        fun container() = LearningContainer(checkNotNull(uid), cache.root) { uid }.apply {
            fakeBehavior = FakeBehavior(delayMs = 0, uploadStepDelayMs = 0)
        }
        val a = container()
        val upload = a.provideUploadDocumentUseCase()(
            UploadDocumentParams(course, "alice", "private.txt", "text/plain", 3, openInputStream = { "abc".byteInputStream() })
        ).last()
        assertTrue(upload.state is UploadState.Success)
        val listA = a.provideObserveDocumentsUseCase()
        assertTrue(listA(course).first().getOrThrow().any { it.documentId == upload.documentId })
        uid = null
        assertTrue(listA(course).first().isFailure)
        uid = "bob"
        assertTrue(listA(course).first().isFailure)
        val docs = container().provideObserveDocumentsUseCase()(course).first().getOrThrow()
        assertTrue(docs.isNotEmpty() && docs.all { it.ownerUid == "bob" })
        assertTrue(docs.none { it.documentId == upload.documentId || it.fileName == "private.txt" })
    }

    @Test
    fun `actual bytes at limit are rejected even if provider understates size`() = runBlocking {
        val result = files.upload(request(alice).copy(openInputStream = {
            ByteArray(20 * 1024 * 1024).inputStream()
        })).last()
        assertTrue(result is UploadState.Failed)
        assertTrue(files.get(alice).isFailure)
        assertFalse(File(cache.root, "documents/alice/same").exists())
    }
}
