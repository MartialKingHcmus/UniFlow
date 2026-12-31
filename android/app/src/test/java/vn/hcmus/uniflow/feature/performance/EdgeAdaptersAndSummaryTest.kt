package vn.hcmus.uniflow.feature.performance

import java.net.SocketTimeoutException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.remote.BearerTokenProvider
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeApiException
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeCurriculumAiExtractor
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeEvidenceStorageGateway
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeHttpRequest
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeHttpResponse
import vn.hcmus.uniflow.feature.performance.data.remote.EdgeHttpTransport
import vn.hcmus.uniflow.feature.performance.data.remote.SimpleJson
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.data.repository.PerformanceAcademicSummaryRepository
import vn.hcmus.uniflow.feature.performance.domain.model.ConductClassification
import vn.hcmus.uniflow.feature.performance.domain.model.ConductComputationResult
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeAcademicSummaryUseCase

class EdgeAdaptersAndSummaryTest {

    private class QueueTransport(
        private val responder: (EdgeHttpRequest, Int) -> EdgeHttpResponse
    ) : EdgeHttpTransport {
        val recordedRequests = mutableListOf<EdgeHttpRequest>()
        override suspend fun execute(request: EdgeHttpRequest): EdgeHttpResponse {
            recordedRequests += request
            return responder(request, recordedRequests.size)
        }
    }

    @Test
    fun `academic summary keeps null GPA when no graded attempts and enforces owner isolation`() = runBlocking {
        val useCase = ComputeAcademicSummaryUseCase()
        val course = Course("c1", "CSC10001", "NMLT", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        val pendingAttempt = CourseAttempt("a1", "u1", "c1", score10 = null, score4 = null, countsTowardGpa = false, status = CourseStatus.STUDYING)

        val emptySummary = useCase.compute(listOf(course), listOf(pendingAttempt))
        assertNull(emptySummary.gpa)
        assertNull(emptySummary.gpaScale)
        assertEquals(0, emptySummary.earnedCredits)
        assertEquals(0, emptySummary.gpaCredits)
        assertFalse(emptySummary.complete)

        val gradedAttempt = pendingAttempt.copy(score10 = 8.5, score4 = 4.0, isPassed = true, countsTowardGpa = true, countsAsEarned = true, status = CourseStatus.PASSED)
        val conduct = ConductComputationResult(
            termId = "HK1",
            selfAssessedScore = 88,
            officialScore = 85,
            classification = ConductClassification.GOOD,
            sectionScores = emptyMap(),
            criterionScores = emptyMap(),
            warnings = emptyList(),
            validEntryCount = 2
        )
        val fullSummary = useCase.compute(
            courses = listOf(course),
            attempts = listOf(gradedAttempt),
            policy = GradingPolicy(verifiedWithUniversity = true),
            conductComputation = conduct
        )
        assertEquals(4.0, fullSummary.gpa!!, 0.001)
        assertEquals(85.0, fullSummary.conductScore!!, 0.001)
        assertTrue(fullSummary.complete)

        val repo = PerformanceAcademicSummaryRepository("uid_owner", FakePerformanceRepository())
        assertNull(repo.getForOwner("uid_other"))
        assertNull(repo.getForOwner("   "))
        val own = repo.getForOwner("uid_owner")
        assertTrue(own != null && own.gpa != null && own.earnedCredits != null)
    }

    @Test
    fun `curriculum extractor parses draft courses and attaches bearer and idempotency headers`() = runBlocking {
        val transport = QueueTransport { _, _ ->
            EdgeHttpResponse(
                200,
                """{
                  "draftCourses": [
                    {
                      "rowIndex": 1,
                      "courseCode": "csc10001",
                      "courseName": "Nhập môn lập trình",
                      "credits": 4,
                      "knowledgeBlock": "FOUNDATION",
                      "isMandatory": true,
                      "recommendedTerm": 1,
                      "prereqCodes": ["mth10001"],
                      "notes": "Nguồn trang 2"
                    }
                  ],
                  "warnings": ["Chưa rõ quy chế tự chọn"],
                  "sourceRef": "doc_ctdt_2026"
                }"""
            )
        }
        val extractor = EdgeCurriculumAiExtractor(
            baseUrl = "https://edge.uniflow.test/",
            tokenProvider = BearerTokenProvider { "tok_1" },
            transport = transport,
            requestIdGenerator = { "req_cur_1" }
        )
        val result = extractor.extractFromDocument("ctdt.pdf", "application/pdf", byteArrayOf(1, 2, 3), "CNTT", "K24")
        assertTrue(result.isSuccess)
        val draft = result.getOrThrow()
        assertEquals(1, draft.items.size)
        assertEquals("CSC10001", draft.items.first().courseCode)
        assertEquals(listOf("MTH10001"), draft.items.first().prereqCodes)
        assertEquals("doc_ctdt_2026", draft.sourceFileId)
        assertEquals(1, draft.warnings.size)

        val sent = transport.recordedRequests.single()
        assertEquals("https://edge.uniflow.test/v1/ai/curriculum-extract", sent.url)
        assertEquals("Bearer tok_1", sent.headers["Authorization"])
        assertEquals("req_cur_1", sent.headers["Idempotency-Key"])
    }

    @Test
    fun `curriculum extractor refreshes token once on 401 and does not retry 403 415 422`() = runBlocking {
        var refreshCalls = 0
        val transport401 = QueueTransport { _, idx ->
            if (idx == 1) EdgeHttpResponse(401, "")
            else EdgeHttpResponse(200, """{"draftCourses":[],"warnings":[]}""")
        }
        val extractor401 = EdgeCurriculumAiExtractor(
            baseUrl = "https://edge.uniflow.test",
            tokenProvider = BearerTokenProvider { force ->
                if (force) {
                    refreshCalls++
                    "tok_refreshed"
                } else {
                    "tok_old"
                }
            },
            transport = transport401
        )
        assertTrue(extractor401.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).isSuccess)
        assertEquals(1, refreshCalls)
        assertEquals(2, transport401.recordedRequests.size)
        assertEquals("Bearer tok_refreshed", transport401.recordedRequests[1].headers["Authorization"])

        for (code in listOf(403, 415, 422)) {
            val t = QueueTransport { _, _ -> EdgeHttpResponse(code, "") }
            val ex = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, t)
            val err = ex.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).exceptionOrNull() as EdgeApiException
            assertEquals(code, err.statusCode)
            assertEquals(1, t.recordedRequests.size)
        }
    }

    @Test
    fun `curriculum extractor handles 429 Retry-After and retries 503 or timeout with same idempotency key`() = runBlocking {
        val t429 = QueueTransport { _, _ -> EdgeHttpResponse(429, "", mapOf("Retry-After" to "30")) }
        val ex429 = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, t429)
        val err429 = ex429.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).exceptionOrNull() as EdgeApiException
        assertEquals(429, err429.statusCode)
        assertEquals("RATE_LIMITED", err429.errorCode)
        assertEquals(30L, err429.retryAfterSeconds)

        val tRetry = QueueTransport { _, idx ->
            when (idx) {
                1 -> throw SocketTimeoutException("read timeout")
                2 -> EdgeHttpResponse(503, "")
                else -> EdgeHttpResponse(200, """{"draftCourses":[],"warnings":[]}""")
            }
        }
        val exRetry = EdgeCurriculumAiExtractor(
            baseUrl = "https://edge.uniflow.test",
            tokenProvider = BearerTokenProvider { "tok" },
            transport = tRetry,
            maxRetries = 2,
            requestIdGenerator = { "stable_key_99" }
        )
        assertTrue(exRetry.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).isSuccess)
        assertEquals(3, tRetry.recordedRequests.size)
        assertTrue(tRetry.recordedRequests.all { it.headers["Idempotency-Key"] == "stable_key_99" })
    }

    @Test
    fun `evidence gateway completes intent put finalize flow and never leaks signed URL on failure`() = runBlocking {
        val sampleBytes = byteArrayOf(10, 20, 30, 40)
        val secretUrl = "https://storage.supabase.test/upload/sign/secret-token-xyz"
        val transport = QueueTransport { req, _ ->
            when {
                req.url.endsWith("/v1/files/upload-intent") -> EdgeHttpResponse(
                    201,
                    """{"intentId":"int_1","versionId":"v1","objectPath":"users/u1/conduct/HK1/e1.webp","signedUploadUrl":"$secretUrl"}"""
                )
                req.method == "PUT" -> EdgeHttpResponse(200, "")
                req.url.endsWith("/v1/files/finalize") -> EdgeHttpResponse(200, """{"status":"READY"}""")
                else -> EdgeHttpResponse(404, "")
            }
        }
        val gw = EdgeEvidenceStorageGateway(
            baseUrl = "https://edge.uniflow.test",
            tokenProvider = BearerTokenProvider { "tok_u1" },
            transport = transport,
            requestIdGenerator = { "req_ev_1" }
        )
        val res = gw.uploadEvidence("HK1", "e1", "e1.webp", sampleBytes)
        assertEquals("users/u1/conduct/HK1/e1.webp", res.getOrThrow())
        assertEquals(3, transport.recordedRequests.size)
        val intentPayload = SimpleJson.parse(String(transport.recordedRequests[0].bodyBytes!!, Charsets.UTF_8)) as Map<*, *>
        assertEquals(SimpleJson.sha256Hex(sampleBytes), intentPayload["sha256"])

        for ((status, expectedCode) in listOf(409 to "CONFLICT", 410 to "INTENT_EXPIRED", 429 to "RATE_LIMITED")) {
            val failTransport = QueueTransport { req, _ ->
                if (req.url.endsWith("/upload-intent")) {
                    EdgeHttpResponse(
                        201,
                        """{"intentId":"int_x","versionId":"v1","objectPath":"users/u1/x.webp","signedUploadUrl":"$secretUrl"}"""
                    )
                } else {
                    EdgeHttpResponse(status, "")
                }
            }
            val failGw = EdgeEvidenceStorageGateway("https://edge.uniflow.test", BearerTokenProvider { "tok" }, failTransport, maxRetries = 0)
            val err = failGw.uploadEvidence("HK1", "e2", "e2.webp", sampleBytes).exceptionOrNull() as EdgeApiException
            assertEquals(expectedCode, err.errorCode)
            assertFalse("Must not leak signedUploadUrl", err.message.contains("secret-token-xyz"))
        }
    }
}
