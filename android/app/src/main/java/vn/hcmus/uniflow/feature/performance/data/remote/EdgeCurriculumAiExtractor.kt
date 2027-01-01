package vn.hcmus.uniflow.feature.performance.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.CurriculumAiDraftResponse
import vn.hcmus.uniflow.feature.performance.domain.usecase.CurriculumAiExtractor
import vn.hcmus.uniflow.feature.performance.domain.usecase.PageRangeSpec

/**
 * Draft/unavailable Edge HTTP client adapter for `POST /v1/ai/curriculum-extract`.
 *
 * IMPORTANT: PR #34 (`supabase/functions/learning-ai/poc3.mjs`) ONLY validates Tutor PoC 3
 * fixtures and does NOT expose a hosted `curriculum-extract` endpoint. This adapter fails closed
 * by default (`endpointEnabled = false`). Future hosted integration must send an authenticated
 * private document/version reference (`docId`/`versionId`) instead of raw filename/hash/size alone.
 * All returned items remain drafts pending mandatory user review before saving.
 */
class EdgeCurriculumAiExtractor(
    private val baseUrl: String,
    private val tokenProvider: BearerTokenProvider,
    private val transport: EdgeHttpTransport = UrlConnectionEdgeHttpTransport(),
    private val maxRetries: Int = 2,
    private val requestIdGenerator: () -> String = { "cur_${UUID.randomUUID()}" },
    private val defaultPageRanges: List<PageRangeSpec> = listOf(PageRangeSpec(start = 1, end = 10)),
    private val endpointEnabled: Boolean = false
) : CurriculumAiExtractor {

    override suspend fun extractFromDocument(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        majorHint: String?,
        cohortHint: String?,
        docId: String?,
        versionId: String?
    ): Result<CurriculumAiDraftResponse> = runCatching {
        if (!endpointEnabled) {
            throw EdgeApiException(
                statusCode = null,
                errorCode = "NOT_DEPLOYED",
                message = "Endpoint /v1/ai/curriculum-extract chưa triển khai trên Cloud (PR #34 mới là fixture Tutor PoC 3). Hãy dùng CSV mẫu hoặc nhập thủ công."
            )
        }
        val cleanBase = baseUrl.trimEnd('/')
        if (cleanBase.isBlank()) {
            throw EdgeApiException(
                statusCode = null,
                errorCode = "NOT_CONFIGURED",
                message = "Chưa cấu hình endpoint Edge AI. Hãy dùng CSV mẫu hoặc nhập thủ công."
            )
        }
        val requestId = EdgeEvidenceStorageGateway.sanitizeSafeId(requestIdGenerator())
        val pageRangeMaps = defaultPageRanges.map { range ->
            mapOf("start" to range.start.coerceAtLeast(1), "end" to range.end.coerceAtLeast(range.start))
        }
        val docRef = buildMap<String, Any?> {
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("sizeBytes", bytes.size)
            put("sha256", SimpleJson.sha256Hex(bytes))
            if (!docId.isNullOrBlank()) {
                put("docId", EdgeEvidenceStorageGateway.sanitizeSafeId(docId))
            }
            if (!versionId.isNullOrBlank()) {
                put("versionId", EdgeEvidenceStorageGateway.sanitizeSafeId(versionId))
            }
        }
        val payload = mapOf(
            "requestId" to requestId,
            "docRef" to docRef,
            "pageRanges" to pageRangeMaps,
            "majorHint" to majorHint,
            "cohortHint" to cohortHint
        )
        val bodyBytes = SimpleJson.encode(payload).toByteArray(Charsets.UTF_8)

        var token = tokenProvider.getIdToken(forceRefresh = false)
            ?: throw EdgeApiException(401, "UNAUTHENTICATED", "Cần đăng nhập trước khi trích xuất tài liệu bằng AI.")
        var refreshedOnce = false
        var transientRetries = 0
        var parsedResult: CurriculumAiDraftResponse? = null

        while (parsedResult == null) {
            val response = try {
                transport.execute(
                    EdgeHttpRequest(
                        method = "POST",
                        url = "$cleanBase/v1/ai/curriculum-extract",
                        headers = mapOf(
                            "Authorization" to "Bearer $token",
                            "Idempotency-Key" to requestId
                        ),
                        bodyBytes = bodyBytes
                    )
                )
            } catch (e: SocketTimeoutException) {
                if (transientRetries < maxRetries) {
                    transientRetries++
                    continue
                }
                throw EdgeApiException(
                    statusCode = null,
                    errorCode = "TIMEOUT",
                    message = "Hết thời gian chờ AI trích xuất CTĐT. Bạn có thể thử lại hoặc nhập CSV.",
                    retryable = true
                )
            } catch (e: IOException) {
                if (transientRetries < maxRetries) {
                    transientRetries++
                    continue
                }
                throw EdgeApiException(
                    statusCode = null,
                    errorCode = "NETWORK_ERROR",
                    message = "Lỗi kết nối tới dịch vụ AI (${e.message ?: "offline"}). Hãy nhập CSV hoặc thử lại.",
                    retryable = true
                )
            }

            when (response.statusCode) {
                in 200..299 -> parsedResult = parseDraftResponse(response.body)
                401 -> {
                    if (!refreshedOnce) {
                        refreshedOnce = true
                        token = tokenProvider.getIdToken(forceRefresh = true)
                            ?: throw EdgeApiException(401, "UNAUTHENTICATED", "Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.")
                        continue
                    }
                    throw EdgeApiException(401, "UNAUTHENTICATED", "Không xác thực được phiên đăng nhập (401).")
                }
                403 -> {
                    val serverError = parseServerError(response.body)
                    throw EdgeApiException(
                        statusCode = 403,
                        errorCode = serverError.first ?: "PERMISSION_DENIED",
                        message = serverError.second ?: "Bạn không có quyền truy cập tài liệu nguồn (403)."
                    )
                }
                415 -> throw EdgeApiException(415, "UNSUPPORTED_MEDIA_TYPE", "Định dạng tài liệu không được hỗ trợ (415).")
                422 -> {
                    val serverError = parseServerError(response.body)
                    throw EdgeApiException(
                        statusCode = 422,
                        errorCode = serverError.first ?: "UNPROCESSABLE_ENTITY",
                        message = serverError.second ?: "Tài liệu vượt giới hạn 12 trang hoặc không đọc được (422)."
                    )
                }
                429 -> {
                    val retryAfter = SimpleJson.headerIgnoreCase(response.headers, "Retry-After")?.trim()?.toLongOrNull()
                    val waitNote = retryAfter?.let { " Thử lại sau ${it}s." } ?: ""
                    throw EdgeApiException(
                        statusCode = 429,
                        errorCode = "RATE_LIMITED",
                        message = "Đã chạm giới hạn lượt gọi AI (429).$waitNote Bạn vẫn có thể dùng CSV offline.",
                        retryAfterSeconds = retryAfter,
                        retryable = true
                    )
                }
                503 -> {
                    if (transientRetries < maxRetries) {
                        transientRetries++
                        continue
                    }
                    val serverError = parseServerError(response.body)
                    val fallbackSuffix = serverError.third?.let { " $it" } ?: " Hãy dùng CSV mẫu hoặc nhập thủ công."
                    throw EdgeApiException(
                        statusCode = 503,
                        errorCode = serverError.first ?: "AI_UNAVAILABLE",
                        message = (serverError.second ?: "Dịch vụ AI tạm thời gián đoạn (503).") + fallbackSuffix,
                        retryable = true
                    )
                }
                else -> throw EdgeApiException(
                    statusCode = response.statusCode,
                    errorCode = "HTTP_${response.statusCode}",
                    message = "Trích xuất AI thất bại (HTTP ${response.statusCode})."
                )
            }
        }
        parsedResult
    }

    private fun parseServerError(body: String): Triple<String?, String?, String?> {
        val root = runCatching { SimpleJson.parse(body) as? Map<*, *> }.getOrNull() ?: return Triple(null, null, null)
        val err = root["error"] as? Map<*, *>
        val code = (err?.get("code") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val msg = (err?.get("message") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val fallback = (root["fallbackNote"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: (err?.get("fallbackNote") as? String)?.trim()?.takeIf { it.isNotEmpty() }
        return Triple(code, msg, fallback)
    }

    private fun parseDraftResponse(body: String): CurriculumAiDraftResponse {
        val root = SimpleJson.parse(body) as? Map<*, *>
            ?: throw EdgeApiException(null, "INVALID_RESPONSE", "Phản hồi AI không đúng định dạng JSON.")
        val rawCourses = (root["draftCourses"] as? List<*>) ?: emptyList<Any?>()
        val items = rawCourses.mapIndexedNotNull { index, raw ->
            val m = raw as? Map<*, *> ?: return@mapIndexedNotNull null
            val code = (m["courseCode"] as? String)?.trim()?.uppercase().orEmpty()
            val name = (m["courseName"] as? String)?.trim().orEmpty()
            if (code.isEmpty() || name.isEmpty()) return@mapIndexedNotNull null
            val blockName = (m["knowledgeBlock"] as? String)?.trim()
            val block = KnowledgeBlock.entries.firstOrNull { it.name.equals(blockName, ignoreCase = true) }
            val prereqs = (m["prereqCodes"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.uppercase() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            CurriculumDraftItem(
                rowIndex = (m["rowIndex"] as? Number)?.toInt() ?: (index + 1),
                courseCode = code,
                courseName = name,
                credits = (m["credits"] as? Number)?.toInt() ?: 0,
                knowledgeBlock = block,
                isMandatory = (m["isMandatory"] as? Boolean) ?: true,
                recommendedTerm = (m["recommendedTerm"] as? Number)?.toInt() ?: 1,
                prereqCodes = prereqs,
                notes = (m["notes"] as? String).orEmpty()
            )
        }
        val warnings = (root["warnings"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val sourceRef = (root["sourceRef"] as? String)?.takeIf { it.isNotBlank() }
            ?: (root["sourceFileId"] as? String)?.takeIf { it.isNotBlank() }
        val fallbackNote = (root["fallbackNote"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        return CurriculumAiDraftResponse(
            items = items,
            warnings = warnings,
            sourceFileId = sourceRef,
            fallbackNote = fallbackNote
        )
    }
}
