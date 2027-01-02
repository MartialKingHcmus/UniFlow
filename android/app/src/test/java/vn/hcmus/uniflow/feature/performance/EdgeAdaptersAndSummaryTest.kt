package vn.hcmus.uniflow.feature.performance

import java.io.File
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.ConductClassification
import vn.hcmus.uniflow.feature.performance.domain.model.ConductComputationResult
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeAcademicSummaryUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceStorageGateway
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductUiState
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel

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
            requestIdGenerator = { "req_cur_1" },
            endpointEnabled = true
        )
        val result = extractor.extractFromDocument(
            fileName = "ctdt.pdf",
            mimeType = "application/pdf",
            bytes = byteArrayOf(1, 2, 3),
            majorHint = "CNTT",
            cohortHint = "K24",
            docId = "doc_ctdt_1",
            versionId = "v1"
        )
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
        val sentJson = SimpleJson.parse(String(sent.bodyBytes!!, Charsets.UTF_8)) as Map<*, *>
        val sentDocRef = sentJson["docRef"] as Map<*, *>
        assertEquals("doc_ctdt_1", sentDocRef["docId"])
        assertEquals("v1", sentDocRef["versionId"])
        val sentRanges = sentJson["pageRanges"] as List<*>
        assertEquals(1, sentRanges.size)
        val firstRange = sentRanges.first() as Map<*, *>
        assertEquals(1L, firstRange["start"])
        assertEquals(10L, firstRange["end"])
    }

    @Test
    fun `curriculum extractor fails closed by default without sending HTTP requests`() = runBlocking {
        val transport = QueueTransport { _, _ -> EdgeHttpResponse(200, "{}") }
        val extractor = EdgeCurriculumAiExtractor(
            baseUrl = "https://edge.uniflow.test/",
            tokenProvider = BearerTokenProvider { "tok_1" },
            transport = transport
        )
        val err = extractor.extractFromDocument("ctdt.pdf", "application/pdf", byteArrayOf(1, 2, 3))
            .exceptionOrNull() as EdgeApiException
        assertEquals("NOT_DEPLOYED", err.errorCode)
        assertEquals(0, transport.recordedRequests.size)
    }

    @Test
    fun `curriculum extractor parses fallbackNote and PR 34 structured error codes`() = runBlocking {
        val okTransport = QueueTransport { _, _ ->
            EdgeHttpResponse(
                200,
                """{"draftCourses":[],"warnings":[],"fallbackNote":"Mở PDF đối chiếu thủ công."}"""
            )
        }
        val okExtractor = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, okTransport, endpointEnabled = true)
        val okDraft = okExtractor.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).getOrThrow()
        assertEquals("Mở PDF đối chiếu thủ công.", okDraft.fallbackNote)

        val err403Transport = QueueTransport { _, _ ->
            EdgeHttpResponse(403, """{"error":{"code":"PERMISSION_DENIED","message":"Không có quyền"}}""")
        }
        val err403 = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, err403Transport, endpointEnabled = true)
            .extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).exceptionOrNull() as EdgeApiException
        assertEquals("PERMISSION_DENIED", err403.errorCode)

        val err503Transport = QueueTransport { _, _ ->
            EdgeHttpResponse(503, """{"error":{"code":"AI_UNAVAILABLE"},"fallbackNote":"Dùng CSV mẫu."}""")
        }
        val err503 = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, err503Transport, maxRetries = 0, endpointEnabled = true)
            .extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).exceptionOrNull() as EdgeApiException
        assertEquals("AI_UNAVAILABLE", err503.errorCode)
        assertTrue(err503.message.contains("Dùng CSV mẫu."))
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
            transport = transport401,
            endpointEnabled = true
        )
        assertTrue(extractor401.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).isSuccess)
        assertEquals(1, refreshCalls)
        assertEquals(2, transport401.recordedRequests.size)
        assertEquals("Bearer tok_refreshed", transport401.recordedRequests[1].headers["Authorization"])

        for (code in listOf(403, 415, 422)) {
            val t = QueueTransport { _, _ -> EdgeHttpResponse(code, "") }
            val ex = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, t, endpointEnabled = true)
            val err = ex.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).exceptionOrNull() as EdgeApiException
            assertEquals(code, err.statusCode)
            assertEquals(1, t.recordedRequests.size)
        }
    }

    @Test
    fun `curriculum extractor handles 429 Retry-After and retries 503 or timeout with same idempotency key`() = runBlocking {
        val t429 = QueueTransport { _, _ -> EdgeHttpResponse(429, "", mapOf("Retry-After" to "30")) }
        val ex429 = EdgeCurriculumAiExtractor("https://edge.uniflow.test", BearerTokenProvider { "tok" }, t429, endpointEnabled = true)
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
            requestIdGenerator = { "stable_key_99" },
            endpointEnabled = true
        )
        assertTrue(exRetry.extractFromDocument("a.pdf", "application/pdf", byteArrayOf(1)).isSuccess)
        assertEquals(3, tRetry.recordedRequests.size)
        assertTrue(tRetry.recordedRequests.all { it.headers["Idempotency-Key"] == "stable_key_99" })
    }

    @Test
    fun `evidence gateway fails closed by default and never sends conduct evidence under LEARNING_DOC`() = runBlocking {
        val transport = QueueTransport { _, _ -> EdgeHttpResponse(201, "{}") }
        val defaultGw = EdgeEvidenceStorageGateway(
            baseUrl = "https://edge.uniflow.test",
            tokenProvider = BearerTokenProvider { "tok_u1" },
            transport = transport
        )
        val uploadErr = defaultGw.uploadEvidence("HK1", "e1", "e1.webp", byteArrayOf(1, 2)).exceptionOrNull() as EdgeApiException
        assertEquals("CONDUCT_SCOPE_NOT_SUPPORTED", uploadErr.errorCode)
        val downloadErr = defaultGw.requestDownloadUrl("doc_1").exceptionOrNull() as EdgeApiException
        assertEquals("CONDUCT_SCOPE_NOT_SUPPORTED", downloadErr.errorCode)
        assertEquals(0, transport.recordedRequests.size)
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
            requestIdGenerator = { "req_ev_1" },
            conductScopeSupported = true
        )
        val res = gw.uploadEvidence("HK1", "e1", "e1.webp", sampleBytes)
        assertEquals("users/u1/conduct/HK1/e1.webp", res.getOrThrow())
        assertEquals(3, transport.recordedRequests.size)
        val intentPayload = SimpleJson.parse(String(transport.recordedRequests[0].bodyBytes!!, Charsets.UTF_8)) as Map<*, *>
        assertEquals(SimpleJson.sha256Hex(sampleBytes), intentPayload["sha256"])
        assertEquals(EdgeEvidenceStorageGateway.CONDUCT_SCOPE, intentPayload["scope"])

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
            val failGw = EdgeEvidenceStorageGateway(
                "https://edge.uniflow.test",
                BearerTokenProvider { "tok" },
                failTransport,
                maxRetries = 0,
                conductScopeSupported = true
            )
            val err = failGw.uploadEvidence("HK1", "e2", "e2.webp", sampleBytes).exceptionOrNull() as EdgeApiException
            assertEquals(expectedCode, err.errorCode)
            assertFalse("Must not leak signedUploadUrl", err.message.contains("secret-token-xyz"))
        }
    }

    @Test
    fun `evidence gateway produces collision-free safe ids, keeps CONDUCT_EVIDENCE scope, and requests download url`() = runBlocking {
        val sampleBytes = byteArrayOf(1, 2, 3, 4)
        val safeIdRegex = Regex("^[A-Za-z0-9_-]{1,128}$")
        val idA = EdgeEvidenceStorageGateway.stableSafeId("ev", "HK1:2026", "e1")
        val idB = EdgeEvidenceStorageGateway.stableSafeId("ev", "HK1 2026", "e1")
        val idC = EdgeEvidenceStorageGateway.stableSafeId("ev", "HK1", "2026_e1")
        val longPrefix = "a".repeat(120)
        val idLong1 = EdgeEvidenceStorageGateway.stableSafeId("ev", "${longPrefix}_alpha", "e1")
        val idLong2 = EdgeEvidenceStorageGateway.stableSafeId("ev", "${longPrefix}_beta", "e1")
        val allIds = listOf(idA, idB, idC, idLong1, idLong2)
        assertEquals(allIds.size, allIds.toSet().size)
        assertTrue(allIds.all { safeIdRegex.matches(it) })

        val secretDownloadUrl = "https://storage.supabase.test/object/sign/secret-download-abc"
        val transport = QueueTransport { req, _ ->
            when {
                req.url.endsWith("/v1/files/upload-intent") -> EdgeHttpResponse(
                    201,
                    """{"intentId":"int_2","versionId":"v1","objectPath":"users/u1/conduct/d1/v1/abc.jpg","signedUploadUrl":"https://storage.supabase.test/up/secret"}"""
                )
                req.method == "PUT" -> EdgeHttpResponse(200, "")
                req.url.endsWith("/v1/files/finalize") -> EdgeHttpResponse(200, """{"status":"READY"}""")
                req.url.endsWith("/v1/files/download-url") -> EdgeHttpResponse(
                    200,
                    """{"signedUrl":"$secretDownloadUrl","expiresAt":"2027-01-01T12:00:00Z","contentType":"image/jpeg"}"""
                )
                else -> EdgeHttpResponse(404, "")
            }
        }
        val gw = EdgeEvidenceStorageGateway(
            baseUrl = "https://edge.uniflow.test",
            tokenProvider = BearerTokenProvider { "tok_u1" },
            transport = transport,
            requestIdGenerator = { "req:ev 1/alpha" },
            conductScopeSupported = true
        )
        val path = gw.uploadEvidence("HK1:2026", "entry 1/x", "proof.jpg", sampleBytes, "image/jpeg").getOrThrow()
        assertEquals("users/u1/conduct/d1/v1/abc.jpg", path)

        val intentReq = transport.recordedRequests[0]
        val intentPayload = SimpleJson.parse(String(intentReq.bodyBytes!!, Charsets.UTF_8)) as Map<*, *>
        assertEquals("CONDUCT_EVIDENCE", intentPayload["scope"])
        assertTrue(safeIdRegex.matches(intentPayload["documentId"] as String))
        assertTrue(safeIdRegex.matches(intentPayload["requestId"] as String))
        assertEquals(intentPayload["requestId"], intentReq.headers["Idempotency-Key"])

        val finalizeReq = transport.recordedRequests[2]
        assertTrue(safeIdRegex.matches(finalizeReq.headers["Idempotency-Key"]!!))

        val download = gw.requestDownloadUrl("doc:1 2", "v:1", "PREVIEW").getOrThrow()
        assertEquals(secretDownloadUrl, download.signedUrl)
        assertEquals("image/jpeg", download.contentType)
        val dlReq = transport.recordedRequests[3]
        assertNull(dlReq.headers["Idempotency-Key"])
        val dlPayload = SimpleJson.parse(String(dlReq.bodyBytes!!, Charsets.UTF_8)) as Map<*, *>
        assertTrue(safeIdRegex.matches(dlPayload["documentId"] as String))
        assertEquals("PREVIEW", dlPayload["purpose"])

        for (serverCode in listOf("SIZE_MISMATCH", "HASH_MISMATCH", "MIME_MISMATCH", "OBJECT_MISSING")) {
            val errTransport = QueueTransport { req, _ ->
                when {
                    req.url.endsWith("/upload-intent") -> EdgeHttpResponse(
                        201,
                        """{"intentId":"int_e","versionId":"v1","objectPath":"users/u1/x.jpg","signedUploadUrl":"https://storage.supabase.test/up/tok"}"""
                    )
                    req.method == "PUT" -> EdgeHttpResponse(200, "")
                    else -> EdgeHttpResponse(
                        409,
                        """{"error":{"code":"$serverCode","message":"Err https://leak.example.test/secret"}}"""
                    )
                }
            }
            val errGw = EdgeEvidenceStorageGateway(
                "https://edge.uniflow.test",
                BearerTokenProvider { "tok" },
                errTransport,
                maxRetries = 0,
                conductScopeSupported = true
            )
            val ex = errGw.uploadEvidence("HK1", "e1", "e1.jpg", sampleBytes, "image/jpeg").exceptionOrNull() as EdgeApiException
            assertEquals(serverCode, ex.errorCode)
            assertFalse(ex.message.contains("leak.example.test"))
        }
    }

    @Test
    fun `ConductViewModel persists returned storagePath when evidence upload succeeds`() = runBlocking {
        val tempFile = File.createTempFile("uniflow_ev_", ".jpg").apply {
            writeBytes(byteArrayOf(11, 22, 33, 44))
            deleteOnExit()
        }
        val repo = FakePerformanceRepository()
        val fakeGw = object : EvidenceStorageGateway {
            override suspend fun uploadEvidence(
                termId: String,
                entryId: String,
                fileName: String,
                webpBytes: ByteArray,
                contentType: String
            ): Result<String> = Result.success("users/u1/docs/ev_${termId}_${entryId}/v1/proof.jpg")
        }
        val vm = ConductViewModel(repository = repo, storageGateway = fakeGw, dispatcher = Dispatchers.Unconfined)
        val field = ConductViewModel::class.java.getDeclaredField("pendingEvidence").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val pendingFlow = field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<ConductEvidenceRef?>
        pendingFlow.value = ConductEvidenceRef(
            localPath = tempFile.absolutePath,
            fileName = tempFile.name,
            compressedBytes = 4
        )
        vm.addRubricEntry("c4_2", "Hiến máu có ảnh", "hm_1", "5", false)
        val state = kotlinx.coroutines.withTimeout(5_000) {
            vm.uiState.first { st ->
                val content = (st as? ConductUiState.Success)?.data ?: return@first false
                content.entries.any { it.title == "Hiến máu có ảnh" && it.evidence?.storagePath != null }
            }
        } as ConductUiState.Success
        val saved = state.data.entries.first { it.title == "Hiến máu có ảnh" }
        assertTrue(saved.evidence?.storagePath?.endsWith("/proof.jpg") == true)
        vm.dispose()
    }

    @Test
    fun `academic summary respects independent eligibility flags and container fails closed when signed out`() = runBlocking {
        val repo = FakePerformanceRepository()
        val pe = Course(
            id = "c_pe001",
            code = "PE001",
            name = "Giáo dục thể chất",
            credits = 2,
            semester = "HK1_2026_2027",
            semesterNumber = 1,
            isRequired = true,
            knowledgeBlock = KnowledgeBlock.GENERAL,
            countsInGpa = false,
            countsTowardEarnedCredits = false
        )
        val cs1 = Course("c_csc10001", "CSC10001", "NMLT", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION)
        val cs4 = Course("c_csc10004", "CSC10004", "CTDL & GT", 4, "HK1_2026_2027", 2, true, KnowledgeBlock.FOUNDATION)
        val useCase = ComputeAcademicSummaryUseCase()
        val attempts = listOf(
            CourseAttempt("a1", "u1", cs1.id, score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true, countsTowardGpa = true, countsAsEarned = true, status = CourseStatus.PASSED),
            CourseAttempt("a2", "u1", cs4.id, score10 = 4.5, score4 = 1.0, letterGrade = "D", isPassed = true, countsTowardGpa = true, countsAsEarned = true, status = CourseStatus.PASSED),
            CourseAttempt("a3", "u1", pe.id, score10 = 8.0, score4 = 3.5, letterGrade = "B+", isPassed = true, countsTowardGpa = false, countsAsEarned = false, gpaEligible = false, earnedCreditEligible = false, status = CourseStatus.PASSED)
        )

        val draftHcmus = useCase.compute(
            courses = listOf(cs1, cs4, pe),
            attempts = attempts,
            policy = GradingPolicy(verifiedWithUniversity = false, scaleTable = GradingPolicy.hcmusDraftScaleTable())
        )
        assertEquals(2.0, draftHcmus.gpa!!, 0.001)
        assertEquals(8, draftHcmus.gpaCredits)
        assertEquals(4, draftHcmus.earnedCredits)
        assertNull(draftHcmus.conductScore)
        assertFalse(draftHcmus.complete)

        val verifiedWithOfficialConduct = useCase.compute(
            courses = listOf(cs1, cs4, pe),
            attempts = attempts,
            policy = GradingPolicy(verifiedWithUniversity = true, scaleTable = GradingPolicy.hcmusDraftScaleTable()),
            conductComputation = ConductComputationResult(
                termId = "HK1_2026_2027",
                selfAssessedScore = 82,
                officialScore = 85,
                classification = ConductClassification.GOOD,
                sectionScores = emptyMap(),
                criterionScores = emptyMap(),
                warnings = emptyList(),
                validEntryCount = 1
            )
        )
        assertTrue(verifiedWithOfficialConduct.complete)
        assertEquals(85.0, verifiedWithOfficialConduct.conductScore!!, 0.001)

        // Signed-out container must fail closed so consumers never receive fake fixture data.
        assertNull(PerformanceContainer.academicSummaryRepositoryFor(null).getForOwner("any_uid"))
        assertNull(PerformanceContainer.academicSummaryRepositoryFor("   ").getForOwner("any_uid"))
        assertNull(PerformanceAcademicSummaryRepository("u_ok", repo).getForOwner("u_other"))
    }
}
