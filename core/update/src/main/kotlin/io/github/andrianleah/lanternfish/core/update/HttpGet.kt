package io.github.andrianleah.lanternfish.core.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Asks for [url] and gives the connection to [answer], whatever the status; it is closed after. [userAgent] is the
 * launcher's own, as the platform's would name the device's model. Every wait has a limit.
 */
internal inline fun <T> httpGet(
    url: String,
    userAgent: String,
    headers: Map<String, String> = emptyMap(),
    answer: (HttpURLConnection) -> T,
): T {
    val connection = URL(url).openConnection() as? HttpURLConnection ?: throw IOException("not an HTTP link: $url")
    try {
        connection.connectTimeout = HTTP_TIMEOUT_MS
        connection.readTimeout = HTTP_TIMEOUT_MS
        connection.setRequestProperty("User-Agent", userAgent)
        headers.forEach(connection::setRequestProperty)
        return answer(connection)
    } finally {
        connection.disconnect()
    }
}

internal val HttpURLConnection.succeeded: Boolean get() = responseCode in 200..299

internal const val HTTP_TIMEOUT_MS = 15_000
