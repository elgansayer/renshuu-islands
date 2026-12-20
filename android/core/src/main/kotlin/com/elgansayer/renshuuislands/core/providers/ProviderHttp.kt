package com.elgansayer.renshuuislands.core.providers

import com.elgansayer.renshuuislands.core.playback.SpeechFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownServiceException

/**
 * Runs provider requests the way engine.js `request()` does: up to three attempts, retrying only
 * HTTP 429 and 5xx after 600 ms then 1200 ms; a whole-exchange timeout; and plain-English
 * failures that never include a response body, URL or key.
 */
class ProviderHttp(
    private val transport: HttpTransport,
    private val retryDelaysMs: List<Long> = listOf(600, 1200),
) {
    suspend fun call(request: HttpRequest, provider: ProviderId, where: String = ""): HttpResponse {
        var attempt = 0
        while (true) {
            val response = try {
                withTimeout(request.timeoutMs.toLong()) { transport.execute(request) }
            } catch (e: TimeoutCancellationException) {
                throw timeout(provider)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                throw timeout(provider)
            } catch (e: ResponseTooLarge) {
                throw SpeechFailure.CorruptAudio("${provider.label} returned more audio than one line can need. Shorten the line and try again.")
            } catch (e: UnknownServiceException) {
                // Android refuses cleartext HTTP unless the network security config allows it.
                throw SpeechFailure.Provider("Android blocked the unencrypted connection to ${provider.label}. This version of the app cannot reach local voice servers.", false)
            } catch (e: IOException) {
                throw unreachable(provider, where)
            }
            if (response.status in 200..299) return response
            val failure = statusFailure(response.status, provider)
            if (failure.retryable && attempt < retryDelaysMs.size) {
                delay(retryDelaysMs[attempt])
                attempt++
                continue
            }
            throw failure
        }
    }

    companion object {
        fun statusFailure(status: Int, provider: ProviderId): SpeechFailure.Provider {
            val who = provider.label
            return when {
                status == 401 || status == 403 -> SpeechFailure.Provider(
                    if (provider.needsKey) "$who rejected the API key or its permissions. Check the key in Voice providers."
                    else "$who refused the request. Check the server's settings.", false,
                )
                status == 404 -> SpeechFailure.Provider("$who could not find that model, voice or address. Check your settings in Voice providers.", false)
                status == 429 -> SpeechFailure.Provider("$who is limiting requests. Please wait a little, then try again.", true)
                status >= 500 -> SpeechFailure.Provider("$who is having problems (error $status). Please try again later.", true)
                status in 400..499 -> SpeechFailure.Provider("$who could not use this request (error $status). Check the voice and model in Voice providers.", false)
                else -> SpeechFailure.Provider("$who returned an unexpected reply (status $status).", false)
            }
        }

        fun timeout(provider: ProviderId) = SpeechFailure.Timeout("${provider.label} took too long to respond. Please try again.")

        fun unreachable(provider: ProviderId, where: String) = SpeechFailure.Provider(
            if (provider.cloud) "Could not connect to ${provider.label}. Check your internet connection, then try again."
            else "Could not connect to ${provider.label}${if (where.isNotEmpty()) " at $where" else ""}. Check that the server is running on this phone.",
            true,
        )

        /** Parses a JSON reply; anything unreadable is corrupt audio, not a crash. */
        fun json(response: HttpResponse, provider: ProviderId): JsonElement = try {
            Json.parseToJsonElement(response.body.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            throw SpeechFailure.CorruptAudio("${provider.label} returned a reply this app could not read. Please try again.")
        }

        val JSON_HEADERS = mapOf("Content-Type" to "application/json")
    }
}
