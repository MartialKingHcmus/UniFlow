package vn.hcmus.uniflow.feature.learning.data.datasource.remote

import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import org.json.JSONObject
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadRequest

internal data class FileUploadIntent(
    val intentId: String,
    val versionId: String,
    val objectPath: String,
    val signedUrl: String,
)

internal interface LearningFilesApi {
    suspend fun reserve(request: UploadRequest, sha256: String, key: String): FileUploadIntent
    fun upload(intent: FileUploadIntent, file: File, mimeType: String)
    suspend fun finalize(intent: FileUploadIntent, key: String)
    suspend fun download(documentId: String, versionId: String, file: File, expectedBytes: Long)
    suspend fun delete(documentId: String, version: Int, key: String)
}

internal class HttpLearningFilesApi(
    endpoint: String,
    private val token: suspend (forceRefresh: Boolean) -> String,
    allowEmulatorHttp: Boolean,
) : LearningFilesApi {
    private val base = URI(endpoint.trimEnd('/'))

    init {
        require(base.host != null && base.userInfo == null && base.query == null && base.fragment == null)
        require(base.scheme == "https" || (
            allowEmulatorHttp && base.scheme == "http" && base.host in setOf("127.0.0.1", "10.0.2.2")
        ))
    }

    override suspend fun reserve(request: UploadRequest, sha256: String, key: String): FileUploadIntent {
        val result = call("POST", "upload-intent", JSONObject()
            .put("documentId", request.documentId)
            .put("courseId", request.courseId)
            .put("fileName", request.fileName)
            .put("mimeType", request.mimeType)
            .put("sizeBytes", request.sizeBytes)
            .put("sha256", sha256), key)
        check(result.getString("documentId") == request.documentId)
        return FileUploadIntent(result.getString("intentId"), result.getString("versionId"),
            result.getString("objectPath"), result.getString("signedUploadUrl"))
    }

    override fun upload(intent: FileUploadIntent, file: File, mimeType: String) {
        connect(signedUri(intent.signedUrl), "PUT") { connection ->
            connection.setRequestProperty("Content-Type", mimeType)
            connection.setRequestProperty("x-upsert", "false")
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(file.length())
            connection.outputStream.use { output -> file.inputStream().use { it.copyTo(output) } }
            val status = connection.responseCode
            if (status !in 200..299) {
                val error = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val code = runCatching { JSONObject(error).optString("error") }.getOrDefault("")
                // An earlier PUT may have succeeded before the response was lost. Finalize checks the bytes.
                if (status !in setOf(400, 409) || code !in setOf("Duplicate", "ResourceAlreadyExists")) {
                    throw StorageException("UNAVAILABLE", "Supabase Storage HTTP $status")
                }
            }
        }
    }

    override suspend fun finalize(intent: FileUploadIntent, key: String) {
        call("POST", "finalize", JSONObject().put("intentId", intent.intentId).put("versionId", intent.versionId), key)
    }

    override suspend fun download(documentId: String, versionId: String, file: File, expectedBytes: Long) {
        val result = call("POST", "download-url", JSONObject().put("documentId", documentId)
            .put("versionId", versionId).put("purpose", "READ"))
        connect(signedUri(result.getString("signedUrl")), "GET") { connection ->
            if (connection.responseCode != 200) throw StorageException("UNAVAILABLE", "Không thể tải tài liệu.")
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        if (copied > expectedBytes) throw StorageException("UNAVAILABLE", "Kích thước tài liệu đã thay đổi.")
                        output.write(buffer, 0, count)
                    }
                    if (copied != expectedBytes) throw StorageException("UNAVAILABLE", "Tệp tải xuống chưa hoàn tất.")
                }
            }
        }
    }

    override suspend fun delete(documentId: String, version: Int, key: String) {
        require(documentId.matches(Regex("[A-Za-z0-9_-]+")))
        call("DELETE", documentId, JSONObject().put("expectedVersion", version), key)
    }

    private suspend fun call(method: String, path: String, body: JSONObject, key: String? = null): JSONObject {
        val payload = body.toString().toByteArray(Charsets.UTF_8)
        repeat(2) { attempt ->
            val bearer = token(attempt > 0)
            val (status, raw) = connect(URI("$base/v1/files/$path"), method) { connection ->
                connection.setRequestProperty("Authorization", "Bearer $bearer")
                connection.setRequestProperty("Content-Type", "application/json")
                key?.let { connection.setRequestProperty("Idempotency-Key", it) }
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(payload.size)
                connection.outputStream.use { it.write(payload) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                code to stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }
            if (status in 200..299) return JSONObject(raw)
            if (status == 401 && attempt == 0) return@repeat
            val apiError = runCatching { JSONObject(raw).optJSONObject("error") }.getOrNull()
            throw StorageException(apiError?.optString("code")?.takeIf(String::isNotBlank) ?: "UNAVAILABLE",
                apiError?.optString("message")?.takeIf(String::isNotBlank) ?: "File API HTTP $status")
        }
        error("Unreachable request state")
    }

    private fun signedUri(value: String): URI = URI(value).also {
        require(it.host == base.host && it.scheme == base.scheme && it.port == base.port &&
            it.userInfo == null && it.fragment == null && it.path.startsWith("/storage/v1/object/")) {
            "Invalid signed Storage URL"
        }
    }

    private inline fun <T> connect(uri: URI, method: String, action: (HttpURLConnection) -> T): T {
        val connection = uri.toURL().openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        try {
            return action(connection)
        } finally {
            connection.disconnect()
        }
    }
}
