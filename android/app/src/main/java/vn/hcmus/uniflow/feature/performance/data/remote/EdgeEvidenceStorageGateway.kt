package vn.hcmus.uniflow.feature.performance.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceStorageGateway

/**
 * Edge HTTP adapter for PoC 1 (`upload-intent -> PUT signedUploadUrl -> finalize`) aligned with
 * `docs/UNIFLOW_ENGINEERING_V2.html`. Never logs or embeds `signedUploadUrl` in error messages.
 */
class EdgeEvidenceStorageGateway(
    private val baseUrl: String,
    private val tokenProvider: BearerTokenProvider,
    private val transport: EdgeHttpTransport = UrlConnectionEdgeHttpTransport(),
    private val maxRetries: Int = 2,
    private val requestIdGenerator: () -> String = { "ev_${UUID.randomUUID()}" }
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
        val intentRequestId = requestIdGenerator()

        // 1) POST /v1/files/upload-intent
        val intentBody = SimpleJson.encode(
            mapOf(
                "requestId" to intentRequestId,
                "scope" to "CONDUCT_EVIDENCE",
                "documentId" to "$termId:$entryId",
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
            throw mapHttpError(putResp.statusCode, putResp.headers, duringUploadPut = true)
        }

        // 3) POST /v1/files/finalize
        val finalizeRequestId = "finalize_$intentRequestId"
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

    private suspend fun executeAuthenticatedJson(
        url: String,
        idempotencyKey: String,
        bodyBytes: ByteArray
    ): EdgeHttpResponse {
        var token = tokenProvider.getIdToken(forceRefresh = false)
            ?: throw EdgeApiException(401, "UNAUTHENTICATED", "Cần đăng nhập để tải ảnh minh chứng.")
        var refreshedOnce = false
        var transientRetries = 0

        while (true) {
            val response = try {
                transport.execute(
                    EdgeHttpRequest(
                        method = "POST",
                        url = url,
                        headers = mapOf(
                            "Authorization" to "Bearer $token",
                            "Idempotency-Key" to idempotencyKey
                        ),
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
                    throw mapHttpError(401, response.headers)
                }
                503 -> {
                    if (transientRetries < maxRetries) {
                        transientRetries++
                        continue
                    }
                    throw mapHttpError(503, response.headers)
                }
                else -> throw mapHttpError(response.statusCode, response.headers)
            }
        }
    }

    private fun mapHttpError(
        statusCode: Int,
        headers: Map<String, String>,
        duringUploadPut: Boolean = false
    ): EdgeApiException = when (statusCode) {
        401 -> EdgeApiException(401, "UNAUTHENTICATED", "Phiên đăng nhập không hợp lệ (401).")
        403 -> EdgeApiException(403, "FORBIDDEN", "Không có quyền tải ảnh minh chứng (403).")
        409 -> EdgeApiException(409, "CONFLICT", "Tệp minh chứng xung đột hoặc sai checksum (409).")
        410 -> EdgeApiException(410, "INTENT_EXPIRED", "Phiên tải ảnh đã hết hạn (410). Vui lòng thử lại.")
        413 -> EdgeApiException(413, "PAYLOAD_TOO_LARGE", "Ảnh minh chứng vượt quá dung lượng cho phép (413).")
        415 -> EdgeApiException(415, "UNSUPPORTED_MEDIA_TYPE", "Chỉ hỗ trợ định dạng ảnh hợp lệ (415).")
        429 -> {
            val retryAfter = SimpleJson.headerIgnoreCase(headers, "Retry-After")?.trim()?.toLongOrNull()
            EdgeApiException(429, "RATE_LIMITED", "Đã chạm giới hạn tải tệp (429).", retryAfterSeconds = retryAfter, retryable = true)
        }
        503 -> EdgeApiException(503, "SERVICE_UNAVAILABLE", "Dịch vụ lưu trữ tạm thời gián đoạn (503).", retryable = true)
        else -> {
            val stage = if (duringUploadPut) "tải byte ảnh" else "xử lý yêu cầu lưu trữ"
            EdgeApiException(statusCode, "HTTP_$statusCode", "Lỗi $stage (HTTP $statusCode).")
        }
    }
}
