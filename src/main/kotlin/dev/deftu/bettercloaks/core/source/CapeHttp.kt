package dev.deftu.bettercloaks.core.source

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.time.Duration

class CapeHttp(private val userAgent: String) {
    private val client = client(HttpClient.Redirect.NORMAL)

    // Anyone on the way can change a plain HTTP answer, so its redirects could lead anywhere.
    private val plainClient = client(HttpClient.Redirect.NEVER)

    /** The body on 2xx, null on 404 or 204. */
    fun get(url: String): ByteArray? {
        val request = HttpRequest.newBuilder(URI.create(url))
            .header("User-Agent", userAgent)
            .GET()
            .build()

        val response = HttpFetch.send(if (request.uri().scheme == "http") plainClient else client, request, MAX_BODY, REQUEST_TIMEOUT)
        val status = response.statusCode()
        return when {
            status == NOT_FOUND || status == NO_CONTENT -> null
            status == TOO_MANY_REQUESTS || status >= SERVER_ERROR -> throw CapeThrottledException(status)
            status / 100 != 2 -> throw IOException("HTTP $status")
            else -> response.body()
        }
    }

    private fun client(redirects: HttpClient.Redirect) =
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT)).followRedirects(redirects).build()

    private companion object {
        const val CONNECT_TIMEOUT = 5L
        val REQUEST_TIMEOUT: Duration = Duration.ofSeconds(15)
        const val NO_CONTENT = 204
        const val NOT_FOUND = 404
        const val TOO_MANY_REQUESTS = 429
        const val SERVER_ERROR = 500
        const val MAX_BODY = 4 shl 20
    }
}
