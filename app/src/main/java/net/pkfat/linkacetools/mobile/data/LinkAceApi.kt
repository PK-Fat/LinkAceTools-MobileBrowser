/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** LinkAce answered, but with an error status. */
class ApiException(val code: Int, message: String) : Exception(message) {
    /** Worth trying again later (rate limit or server trouble), vs. a real "no". */
    val retryable: Boolean get() = code == 429 || code >= 500
}

/**
 * A tiny client for the LinkAce v2 API — just the calls this app needs.
 * [baseUrl] is the address you open LinkAce at, e.g. https://links.example.com
 */
class LinkAceApi(private val baseUrl: String, private val token: String) {

    /** Checks the URL and token by asking for a single list. */
    suspend fun testConnection() {
        execute(request("/api/v2/lists?per_page=1").get().build())
    }

    suspend fun lists(): List<LinkAceList> =
        fetchAll("/api/v2/lists", LinkAceList.serializer()).sortedBy { it.name.lowercase() }

    suspend fun tags(): List<LinkAceTag> =
        fetchAll("/api/v2/tags", LinkAceTag.serializer()).sortedBy { it.name.lowercase() }

    /**
     * Links in one list ([listId]), or in no list at all when [listId] is null.
     * Uses search/links like the Sidebar Browser, since it includes each link's tags.
     */
    suspend fun linksInList(listId: Long?): List<LinkAceLink> =
        searchLinks(if (listId == null) "empty_lists=1" else "only_lists=$listId")

    /** Links with one tag ([tagId]), or with no tags when [tagId] is null. */
    suspend fun linksWithTag(tagId: Long?): List<LinkAceLink> =
        searchLinks(if (tagId == null) "empty_tags=1" else "only_tags=$tagId")

    private suspend fun searchLinks(filter: String): List<LinkAceLink> =
        fetchAll("/api/v2/search/links?$filter&order_by=title:asc", LinkAceLink.serializer())

    suspend fun createLink(link: NewLink) {
        // Sent as bytes on purpose: OkHttp turns a String body's type into
        // "application/json; charset=utf-8", and LinkAce rejects that with 415.
        val body = json.encodeToString(NewLink.serializer(), link)
            .toByteArray(Charsets.UTF_8)
            .toRequestBody("application/json".toMediaType())
        execute(request("/api/v2/links").post(body).build())
    }

    // LinkAce ignores per_page=-1 on some setups, so page through instead
    // (same approach as the Sidebar Browser).
    private suspend fun <T> fetchAll(path: String, item: KSerializer<T>): List<T> {
        val all = mutableListOf<T>()
        val sep = if ('?' in path) "&" else "?"
        var page = 1
        do {
            val body = execute(request("$path${sep}per_page=$PAGE_SIZE&page=$page").get().build())
            val parsed = json.decodeFromString(Page.serializer(item), body)
            all += parsed.data
            page++
        } while (page <= parsed.lastPage)
        return all
    }

    private fun request(path: String): Request.Builder =
        Request.Builder()
            .url(baseUrl + path)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $token")

    private sealed interface Outcome {
        data class Ok(val body: String) : Outcome
        data class Wait(val seconds: Long) : Outcome
    }

    /**
     * Runs a request and returns the body. On HTTP 429 (LinkAce's default limit
     * is 60 requests a minute) it waits for Retry-After and tries again, twice.
     * Throws [ApiException] for error statuses and [IOException] when the
     * server can't be reached.
     */
    private suspend fun execute(request: Request): String {
        repeat(MAX_ATTEMPTS) { attempt ->
            val outcome = withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    when {
                        res.isSuccessful -> Outcome.Ok(body)
                        res.code == 429 && attempt < MAX_ATTEMPTS - 1 ->
                            Outcome.Wait(res.header("Retry-After")?.toLongOrNull() ?: 5L)
                        else -> throw ApiException(res.code, describe(res.code, body))
                    }
                }
            }
            when (outcome) {
                is Outcome.Ok -> return outcome.body
                is Outcome.Wait -> delay(outcome.seconds.coerceIn(1L, 30L) * 1000L)
            }
        }
        throw IOException("LinkAce didn't answer after $MAX_ATTEMPTS tries.")
    }

    /** Turns an error response into one readable sentence. */
    private fun describe(code: Int, body: String): String {
        val serverMessage = runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            // Validation errors look like {"message": "...", "errors": {"url": ["..."]}}
            val firstFieldError = obj["errors"]?.jsonObject?.values
                ?.firstOrNull()?.jsonArray?.firstOrNull()?.jsonPrimitive?.content
            firstFieldError ?: obj["message"]?.jsonPrimitive?.content
        }.getOrNull()?.takeIf { it.isNotBlank() }

        return when (code) {
            401 -> "LinkAce didn't accept the API token (401). Check it in Settings."
            403 -> "That API token isn't allowed to do this (403)."
            404 -> "Nothing found at that address (404). Check the server URL in Settings."
            429 -> "LinkAce's rate limit was hit (429). Try again in a minute."
            else -> serverMessage?.let { "$it ($code)" } ?: "LinkAce returned an error ($code)."
        }
    }

    companion object {
        private const val PAGE_SIZE = 100
        private const val MAX_ATTEMPTS = 3

        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

        private val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        /**
         * Cleans up whatever gets pasted into the Server URL field:
         * adds https:// if missing, drops a trailing slash or /api/v2.
         */
        fun normalizeBaseUrl(raw: String): String {
            var url = raw.trim().trimEnd('/')
            if (url.isNotEmpty() && "://" !in url) url = "https://$url"
            return url.removeSuffix("/api/v2").removeSuffix("/api/v1").trimEnd('/')
        }
    }
}

/** A message that's fit to show in the UI, whatever went wrong. */
fun Throwable.friendlyMessage(): String = when (this) {
    is ApiException -> message ?: "LinkAce returned an error."
    is IOException -> "Couldn't reach LinkAce. Check your connection and the server URL."
    is IllegalArgumentException -> "The server URL doesn't look right. Check it in Settings."
    else -> message ?: "Something went wrong."
}
