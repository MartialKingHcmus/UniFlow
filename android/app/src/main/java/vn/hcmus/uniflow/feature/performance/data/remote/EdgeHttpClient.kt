package vn.hcmus.uniflow.feature.performance.data.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class EdgeHttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val bodyBytes: ByteArray? = null,
    val contentType: String? = "application/json",
    val connectTimeoutMs: Int = 10_000,
    val readTimeoutMs: Int = 20_000
)

data class EdgeHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
)

interface EdgeHttpTransport {
    suspend fun execute(request: EdgeHttpRequest): EdgeHttpResponse
}

fun interface BearerTokenProvider {
    suspend fun getIdToken(forceRefresh: Boolean): String?
}

class EdgeApiException(
    val statusCode: Int?,
    val errorCode: String,
    override val message: String,
    val retryAfterSeconds: Long? = null,
    val retryable: Boolean = false
) : RuntimeException(message)

/**
 * Dependency-free HTTP transport backed by [HttpURLConnection] on [Dispatchers.IO].
 */
class UrlConnectionEdgeHttpTransport : EdgeHttpTransport {
    override suspend fun execute(request: EdgeHttpRequest): EdgeHttpResponse = withContext(Dispatchers.IO) {
        val connection = (URL(request.url).openConnection() as HttpURLConnection).apply {
            requestMethod = request.method
            connectTimeout = request.connectTimeoutMs
            readTimeout = request.readTimeoutMs
            doInput = true
            useCaches = false
            request.headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (request.bodyBytes != null) {
                doOutput = true
                request.contentType?.let { setRequestProperty("Content-Type", it) }
                setFixedLengthStreamingMode(request.bodyBytes.size)
            }
        }
        try {
            if (request.bodyBytes != null) {
                connection.outputStream.use { out -> out.write(request.bodyBytes) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val headers = buildMap {
                connection.headerFields.forEach { (k, values) ->
                    if (!k.isNullOrBlank() && !values.isNullOrEmpty()) {
                        put(k, values.first())
                    }
                }
            }
            EdgeHttpResponse(statusCode = code, body = body, headers = headers)
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Pure Kotlin minimal JSON encoder/decoder + SHA-256 hex helper so Edge adapters
 * run cleanly in JVM unit tests without `org.json` stubs or extra Gradle dependencies.
 */
internal object SimpleJson {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hexChars = "0123456789abcdef"
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xff
            sb.append(hexChars[v ushr 4])
            sb.append(hexChars[v and 0x0f])
        }
        return sb.toString()
    }

    fun headerIgnoreCase(headers: Map<String, String>, key: String): String? =
        headers.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value

    fun encode(value: Any?): String = when (value) {
        null -> "null"
        is String -> encodeString(value)
        is Boolean, is Number -> value.toString()
        is Map<*, *> -> value.entries.joinToString(prefix = "{", postfix = "}") { (k, v) ->
            "${encodeString(k.toString())}:${encode(v)}"
        }
        is Iterable<*> -> value.joinToString(prefix = "[", postfix = "]") { encode(it) }
        else -> encodeString(value.toString())
    }

    private fun encodeString(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch < ' ') {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    fun parse(json: String): Any? = Parser(json).parseValue()

    private class Parser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IOException("JSON rỗng hoặc kết thúc sớm")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> consumeLiteral("true", true)
                'f' -> consumeLiteral("false", false)
                'n' -> consumeLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IOException("Ký tự JSON không hợp lệ tại vị trí $pos: '${src[pos]}'")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw IOException("Thiếu key chuỗi tại vị trí $pos")
                val key = parseString()
                skipWhitespace()
                if (peek() != ':') throw IOException("Thiếu ':' tại vị trí $pos")
                pos++
                map[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IOException("Thiếu ',' hoặc '}' tại vị trí $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IOException("Thiếu ',' hoặc ']' tại vị trí $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IOException("Escape kết thúc sớm")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IOException("Unicode escape ngắn")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IOException("Escape không hợp lệ: \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IOException("Chuỗi JSON chưa đóng")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (peek() == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloat = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLongOrNull() ?: token.toDouble()
        }

        private fun <T> consumeLiteral(literal: String, value: T): T {
            if (!src.startsWith(literal, pos)) throw IOException("Literal JSON không hợp lệ tại $pos")
            pos += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos] in " \t\r\n") pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null
    }
}
