package com.elgansayer.renshuuislands.core.providers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

/** One HTTP exchange. Keys travel only in [headers]; never in [url]. */
class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: ByteArray? = null,
    /** Whole-exchange limit; also used as the socket read timeout. */
    val timeoutMs: Int = 45_000,
)

/** A complete response. Header names are lower case. */
class HttpResponse(val status: Int, val headers: Map<String, String>, val body: ByteArray) {
    fun header(name: String): String? = headers[name.lowercase()]
    val contentType: String get() = header("content-type").orEmpty().lowercase()
}

/** Raised by a transport when a reply is larger than it will hold in memory. */
class ResponseTooLarge(limit: Int) : IOException("response larger than $limit bytes")

/** The network seam. Tests inject a fake or point the real one at a loopback mock server. */
interface HttpTransport {
    /** Performs the exchange. Throws [IOException] for network faults; never for HTTP statuses. */
    suspend fun execute(request: HttpRequest): HttpResponse
}

/**
 * [HttpURLConnection] transport. Redirects are not followed (a key is never forwarded to another
 * host), nothing is cached, and cancelling the caller closes the socket.
 */
class UrlConnectionTransport(
    private val maxResponseBytes: Int = 32 * 1024 * 1024,
    private val userAgent: String = "RenshuuIslands-Android",
) : HttpTransport {

    override suspend fun execute(request: HttpRequest): HttpResponse {
        val conn = URI(request.url).toURL().openConnection() as HttpURLConnection
        return suspendCancellableCoroutine { cont ->
            // Closing the socket unblocks the worker; the caller resumes at once with the cancellation.
            cont.invokeOnCancellation { conn.disconnect() }
            Dispatchers.IO.asExecutor().execute {
                val result = runCatching { perform(conn, request) }
                cont.resumeWith(result)
            }
        }
    }

    private fun perform(conn: HttpURLConnection, request: HttpRequest): HttpResponse {
        try {
            conn.requestMethod = request.method
            conn.connectTimeout = minOf(request.timeoutMs, 10_000)
            conn.readTimeout = request.timeoutMs
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.setRequestProperty("User-Agent", userAgent)
            request.headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val body = request.body
            if (body != null) {
                conn.doOutput = true
                conn.setFixedLengthStreamingMode(body.size)
                conn.outputStream.use { it.write(body) }
            }
            val status = conn.responseCode
            val stream: InputStream? = if (status >= 400) conn.errorStream else conn.inputStream
            // Error bodies are read only to free the connection; they are never shown.
            val limit = if (status >= 400) 64 * 1024 else maxResponseBytes
            val bytes = stream?.use { readLimited(it, limit, status >= 400) } ?: ByteArray(0)
            val headers = conn.headerFields.orEmpty()
                .filterKeys { it != null }
                .map { (k, v) -> k.lowercase() to v.joinToString(",") }
                .toMap()
            return HttpResponse(status, headers, bytes)
        } catch (e: IOException) {
            conn.disconnect()
            throw e
        }
    }

    private fun readLimited(input: InputStream, limit: Int, truncate: Boolean): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            if (out.size() + n > limit) {
                if (truncate) { out.write(buf, 0, limit - out.size()); break }
                throw ResponseTooLarge(limit)
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}

/** JavaScript `encodeURIComponent`, so query strings and paths match the web app byte for byte. */
fun encodeUriComponent(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8)
        .replace("+", "%20")
        .replace("%21", "!")
        .replace("%27", "'")
        .replace("%28", "(")
        .replace("%29", ")")
        .replace("%7E", "~")
