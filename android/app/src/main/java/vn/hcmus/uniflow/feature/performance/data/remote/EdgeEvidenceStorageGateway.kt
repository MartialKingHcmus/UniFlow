package vn.hcmus.uniflow.feature.performance.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceStorageGateway
import vn.hcmus.uniflow.feature.performance.domain.usecase.SignedDownloadGrant

/**
 * Edge HTTP adapter for PoC 1 (`upload-intent -> PUT signedUploadUrl -> finalize`, plus
 * `download-url`) aligned with `supabase/functions/files-api/core.mjs` (PR #32).
 * Never logs or embeds `signedUploadUrl` or `signedUrl` in error messages.
 */
class EdgeEvidenceStorageGateway(
    private val baseUrl: String,
    private val tokenProvider: BearerTokenProvider,
    private val transport: EdgeHttpTransport = UrlConnectionEdgeHttpTransport(),
    private val maxRetries: Int = 2,
    private val requestIdGenerator: () -> String = { "ev_${UUID.randomUUID()}" },
    private val uploadScope: String = DEFAULT_UPLOAD_SCOPE
) : EvidenceStorageGateway {

    override suspend fun uploadEvidence(
        termId: String,
        entryId: String,
        fileName: String,
        webpBytes: ByteArray,
        contentType: String
    ): Result<String> = runCatching {
        val cleanBase = baseUrl.trimEnd('/')
        if (cleanBase.isBlank()) {
            throw EdgeApiException(
                statusCode = null,
                errorCode = "NOT_CONFIGURED",
                message = "Chưa cấu hình endpoint lưu trữ minh chứng. Ảnh WebP vẫn được giữ cục bộ."
            )
        }
        val sha256 = SimpleJson.sha256Hex(webpBytes)
        val intentRequestId = sanitizeSafeId(requestIdGenerator())
        val safeDocumentId = sanitizeSafeId("ev_${termId}_${entryId}")

        // 1) POST /v1/files/upload-intent
        val intentBody = SimpleJson.encode(
            mapOf(
                "requestId" to intentRequestId,
                "scope" to uploadScope,
                "documentId" to safeDocumentId,
                "fileName" to fileName,
                "mimeType" to contentType,
                "sizeBytes" to webpBytes.size,
                "sha256" to sha256
            )
        ).toByteArray(Charsets.UTF_8)

        val intentResp = executeAuthenticatedJson(
            url = "$cleanBase/v1/files/upload-intent",
            idempotencyKey = intentRequestId,
            bodyBytes = intentBody
        )
        val intentJson = SimpleJson.parse(intentResp.body) as? Map<*, *>
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Phản hồi tạo upload-intent không hợp lệ.")
        val intentId = (intentJson["intentId"] as? String)?.takeIf { it.isNotBlank() }
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Thiếu intentId trong phản hồi upload-intent.")
        val versionId = (intentJson["versionId"] as? String)?.takeIf { it.isNotBlank() } ?: "v1"
        val objectPath = (intentJson["objectPath"] as? String)?.takeIf { it.isNotBlank() }
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Thiếu objectPath trong phản hồi upload-intent.")
        val signedUploadUrl = (intentJson["signedUploadUrl"] as? String)?.takeIf { it.isNotBlank() }
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Thiếu địa chỉ tải lên trong phản hồi upload-intent.")

        // 2) PUT bytes directly to signedUploadUrl (do not leak URL in any error/log)
        var putAttempt = 0
        while (true) {
            val putResp = try {
                transport.execute(
                    EdgeHttpRequest(
                        method = "PUT",
                        url = signedUploadUrl,
                        bodyBytes = webpBytes,
                        contentType = contentType
                    )
                )
            } catch (_: SocketTimeoutException) {
                if (putAttempt < maxRetries) {
                    putAttempt++
                    continue
                }
                throw EdgeApiException(null, "UPLOAD_TIMEOUT", "Quá thời gian tải ảnh minh chứng lên Storage.", retryable = true)
            } catch (_: IOException) {
                if (putAttempt < maxRetries) {
                    putAttempt++
                    continue
                }
                throw EdgeApiException(null, "UPLOAD_IO_ERROR", "Lỗi mạng khi tải ảnh minh chứng lên Storage.", retryable = true)
            }
            if (putResp.statusCode in 200..299) break
            if (putResp.statusCode == 503 && putAttempt < maxRetries) {
                putAttempt++
                continue
            }
            throw mapHttpError(
                statusCode = putResp.statusCode,
                headers = putResp.headers,
                body = putResp.body,
                duringUploadPut = true,
                secretUrls = listOf(signedUploadUrl)
            )
        }

        // 3) POST /v1/files/finalize
        val finalizeRequestId = sanitizeSafeId("fin_$intentRequestId")
        val finalizeBody = SimpleJson.encode(
            mapOf(
                "requestId" to finalizeRequestId,
                "intentId" to intentId,
                "versionId" to versionId
            )
        ).toByteArray(Charsets.UTF_8)

        val finalizeResp = executeAuthenticatedJson(
            url = "$cleanBase/v1/files/finalize",
            idempotencyKey = finalizeRequestId,
            bodyBytes = finalizeBody
        )
        val finalizeJson = SimpleJson.parse(finalizeResp.body) as? Map<*, *>
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Phản hồi finalize không hợp lệ.")
        val status = (finalizeJson["status"] as? String).orEmpty()
        if (status != "READY") {
            throw EdgeApiException(null, "FINALIZE_NOT_READY", "Trạng thái minh chứng chưa sẵn sàng ($status).")
        }
        objectPath
    }

    override suspend fun requestDownloadUrl(
        documentId: String,
        versionId: String?,
        purpose: String
    ): Result<SignedDownloadGrant> = runCatching {
        val cleanBase = baseUrl.trimEnd('/')
        if (cleanBase.isBlank()) {
            throw EdgeApiException(
                statusCode = null,
                errorCode = "NOT_CONFIGURED",
                message = "Chưa cấu hình endpoint lưu trữ minh chứng."
            )
        }
        val normalizedPurpose = purpose.trim().uppercase()
        if (normalizedPurpose !in ALLOWED_PURPOSES) {
            throw EdgeApiException(
                statusCode = 400,
                errorCode = "INVALID_ARGUMENT",
                message = "Mục đích tải tệp không hợp lệ ($normalizedPurpose)."
            )
        }
        val safeDocId = sanitizeSafeId(documentId)
        val payload = buildMap<String, Any?> {
            put("documentId", safeDocId)
            if (!versionId.isNullOrBlank()) {
                put("versionId", sanitizeSafeId(versionId))
            }
            put("purpose", normalizedPurpose)
        }
        val resp = executeAuthenticatedJson(
            url = "$cleanBase/v1/files/download-url",
            idempotencyKey = null,
            bodyBytes = SimpleJson.encode(payload).toByteArray(Charsets.UTF_8)
        )
        val json = SimpleJson.parse(resp.body) as? Map<*, *>
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Phản hồi download-url không hợp lệ.")
        val signedUrl = (json["signedUrl"] as? String)?.takeIf { it.isNotBlank() }
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Thiếu signedUrl trong phản hồi download-url.")
        val expiresAt = (json["expiresAt"] as? String).orEmpty()
        val contentType = (json["contentType"] as? String).orEmpty()
        SignedDownloadGrant(
            signedUrl = signedUrl,
            expiresAtIso = expiresAt,
            contentType = contentType
        )
    }

    private suspend fun executeAuthenticatedJson(
        url: String,
        idempotencyKey: String?,
        bodyBytes: ByteArray
    ): EdgeHttpResponse {
        var token = tokenProvider.getIdToken(forceRefresh = false)
            ?: throw EdgeApiException(401, "UNAUTHENTICATED", "Cần đăng nhập để tải ảnh minh chứng.")
        var refreshedOnce = false
        var transientRetries = 0

        while (true) {
            val headers = buildMap {
                put("Authorization", "Bearer $token")
                if (!idempotencyKey.isNullOrBlank()) {
                    put("Idempotency-Key", idempotencyKey)
                }
            }
            val response = try {
                transport.execute(
                    EdgeHttpRequest(
                        method = "POST",
                        url = url,
                        headers = headers,
                        bodyBytes = bodyBytes
                    )
                )
            } catch (_: SocketTimeoutException) {
                if (transientRetries < maxRetries) {
                    transientRetries++
                    continue
                }
                throw EdgeApiException(null, "TIMEOUT", "Quá thời gian kết nối tới dịch vụ lưu trữ.", retryable = true)
            } catch (_: IOException) {
                if (transientRetries < maxRetries) {
                    transientRetries++
                    continue
                }
                throw EdgeApiException(null, "NETWORK_ERROR", "Không thể kết nối tới dịch vụ lưu trữ.", retryable = true)
            }

            when (response.statusCode) {
                in 200..299 -> return response
                401 -> {
                    if (!refreshedOnce) {
                        refreshedOnce = true
                        token = tokenProvider.getIdToken(forceRefresh = true)
                            ?: throw EdgeApiException(401, "UNAUTHENTICATED", "Phiên đăng nhập hết hạn.")
                        continue
                    }
                    throw mapHttpError(401, response.headers, response.body)
                }
                503 -> {
                    if (transientRetries < maxRetries) {
                        transientRetries++
                        continue
                    }
                    throw mapHttpError(503, response.headers, response.body)
                }
                else -> throw mapHttpError(response.statusCode, response.headers, response.body)
            }
        }
    }

    private fun mapHttpError(
        statusCode: Int,
        headers: Map<String, String>,
        body: String = "",
        duringUploadPut: Boolean = false,
        secretUrls: List<String> = emptyList()
    ): EdgeApiException {
        val parsedError = runCatching {
            val root = SimpleJson.parse(body) as? Map<*, *>
            root?.get("error") as? Map<*, *>
        }.getOrNull()
        val serverCode = (parsedError?.get("code") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val serverRetryable = parsedError?.get("retryable") as? Boolean
        val rawServerMsg = (parsedError?.get("message") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val safeServerMsg = rawServerMsg?.let { msg -> redactSecretUrls(msg, secretUrls) }

        val defaultCode = when (statusCode) {
            400 -> "INVALID_ARGUMENT"
            401 -> "UNAUTHENTICATED"
            403 -> "FORBIDDEN"
            404 -> "NOT_FOUND"
            409 -> "CONFLICT"
            410 -> "INTENT_EXPIRED"
            413 -> "PAYLOAD_TOO_LARGE"
            415 -> "UNSUPPORTED_MEDIA_TYPE"
            429 -> "RATE_LIMITED"
            503 -> "SERVICE_UNAVAILABLE"
            else -> "HTTP_$statusCode"
        }
        val effectiveCode = serverCode ?: defaultCode
        val retryAfter = if (statusCode == 429) {
            SimpleJson.headerIgnoreCase(headers, "Retry-After")?.trim()?.toLongOrNull()
        } else {
            null
        }
        val effectiveRetryable = serverRetryable ?: (statusCode == 429 || statusCode == 503)

        val defaultMessage = when (statusCode) {
            400 -> "Dữ liệu yêu cầu lưu trữ không hợp lệ (400)."
            401 -> "Phiên đăng nhập không hợp lệ (401)."
            403 -> "Không có quyền tải ảnh minh chứng (403)."
            404 -> "Không tìm thấy tệp minh chứng (404)."
            409 -> "Tệp minh chứng xung đột hoặc sai checksum (409)."
            410 -> "Phiên tải ảnh đã hết hạn (410). Vui lòng thử lại."
            413 -> "Ảnh minh chứng vượt quá dung lượng cho phép (413)."
            415 -> "Chỉ hỗ trợ định dạng ảnh hợp lệ (415)."
            429 -> "Đã chạm giới hạn tải tệp (429)."
            503 -> "Dịch vụ lưu trữ tạm thời gián đoạn (503)."
            else -> {
                val stage = if (duringUploadPut) "tải byte ảnh" else "xử lý yêu cầu lưu trữ"
                "Lỗi $stage (HTTP $statusCode)."
            }
        }
        val finalMessage = if (safeServerMsg != null && !duringUploadPut) {
            "$safeServerMsg ($effectiveCode)"
        } else {
            defaultMessage
        }
        return EdgeApiException(
            statusCode = statusCode,
            errorCode = effectiveCode,
            message = finalMessage,
            retryAfterSeconds = retryAfter,
            retryable = effectiveRetryable
        )
    }

    private fun redactSecretUrls(message: String, secretUrls: List<String>): String {
        var sanitized = message
        secretUrls.forEach { secret ->
            if (secret.isNotBlank()) {
                sanitized = sanitized.replace(secret, "[REDACTED_URL]")
            }
        }
        return sanitized
            .replace(Regex("https?://[^\\s]+"), "[REDACTED_URL]")
            .take(240)
    }

    companion object {
        const val DEFAULT_UPLOAD_SCOPE = "LEARNING_DOC"
        const val CONDUCT_SCOPE = "CONDUCT_EVIDENCE"
        val ALLOWED_PURPOSES = setOf("READ", "DOWNLOAD", "PREVIEW")
        private const val MAX_SAFE_ID_LEN = 128

        /**
         * Normalizes any identifier to match `SAFE_ID_REGEX = /^[A-Za-z0-9_-]{1,128}$/`
         * enforced by `supabase/functions/files-api/core.mjs`.
         */
        internal fun sanitizeSafeId(raw: String, maxLen: Int = MAX_SAFE_ID_LEN): String {
            val cleaned = raw.trim()
                .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                .replace(Regex("_+"), "_")
                .trim('_')
            val capped = if (cleaned.length > maxLen) cleaned.take(maxLen).trimEnd('_') else cleaned
            return capped.ifEmpty { "id_${UUID.randomUUID().toString().replace("-", "")}".take(maxLen) }
        }
    }
}
