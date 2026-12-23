package com.family.recipefinder.data.photo

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

/** Searches Wikimedia Commons. Only the name of a dish is sent; no key or account is needed. */
internal class CommonsClient(
    private val http: OkHttpClient = OkHttpClient(),
    private val api: String = "https://commons.wikimedia.org/w/api.php",
) {
    @Throws(IOException::class)
    suspend fun search(dish: String): List<CommonsFile> {
        val url = api.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("formatversion", "2")
            .addQueryParameter("generator", "search")
            .addQueryParameter("gsrnamespace", "6") // Files
            .addQueryParameter("gsrlimit", "30")
            .addQueryParameter("gsrsearch", "$dish filetype:bitmap")
            .addQueryParameter("prop", "imageinfo")
            .addQueryParameter("iiprop", "url|mime|timestamp|extmetadata|commonmetadata")
            .addQueryParameter("iiurlwidth", "$WIDTH")
            .addQueryParameter("iiextmetadatafilter", "Artist|LicenseShortName|Categories|ImageDescription|Credit|UsageTerms")
            .build()
        val body = get(url.toString()).decodeToString()
        return try {
            parse(body)
        } catch (e: IllegalArgumentException) {
            throw IOException("Unexpected answer from Wikimedia Commons", e)
        }
    }

    @Throws(IOException::class)
    suspend fun get(url: String): ByteArray {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        var response = http.newCall(request).executeAsync()
        if (response.code == 429) {
            // Wikimedia says how long to wait. A short wait is worth it; otherwise the next visit tries again.
            val seconds = response.header("Retry-After")?.toLongOrNull() ?: MAX_WAIT_SECONDS
            response.close()
            if (seconds > MAX_WAIT_SECONDS) throw IOException("Asked to wait $seconds s")
            delay(seconds * 1_000)
            response = http.newCall(request).executeAsync()
        }
        return withContext(Dispatchers.IO) {
            response.use {
                if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
                if (it.body.contentLength() > MAX_BYTES) throw IOException("Too large")
                it.body.bytes()
            }
        }
    }

    companion object {
        private const val MAX_WAIT_SECONDS = 15L
        private const val WIDTH = 960
        private const val MAX_BYTES = 12_000_000L
        private const val USER_AGENT = "RecipeFinder/1.0 (private Android app) okhttp"

        fun parse(body: String): List<CommonsFile> {
            val query = Json.parseToJsonElement(body).jsonObject["query"] as? JsonObject ?: return emptyList()
            return (query["pages"] as? JsonArray).orEmpty().mapNotNull { page ->
                if (page !is JsonObject) return@mapNotNull null
                val info = (page["imageinfo"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return@mapNotNull null
                val extra = info["extmetadata"] as? JsonObject
                fun meta(key: String) = ((extra?.get(key) as? JsonObject)?.get("value") as? JsonPrimitive)?.contentOrNull.orEmpty()
                val camera = (info["commonmetadata"] as? JsonArray).orEmpty().any {
                    it is JsonObject && it.text("name") in CAMERA_FIELDS && it.text("value").isNotBlank()
                }
                CommonsFile(
                    title = page.text("title"),
                    rank = (page["index"] as? JsonPrimitive)?.intOrNull ?: Int.MAX_VALUE,
                    mime = info.text("mime"),
                    imageUrl = info.text("thumburl").ifEmpty { info.text("url") },
                    pageUrl = info.text("descriptionurl"),
                    uploaded = info.text("timestamp"),
                    hasCamera = camera,
                    author = plain(meta("Artist")).ifEmpty { "Unknown author" }.take(80),
                    licence = plain(meta("LicenseShortName")),
                    notes = listOf("Categories", "ImageDescription", "Credit", "Artist", "UsageTerms").joinToString(" ") { plain(meta(it)) },
                ).takeIf { it.imageUrl.startsWith("http") }
            }
        }

        private val CAMERA_FIELDS = setOf("Model", "Make")

        private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()

        /** Commons returns small pieces of HTML. */
        private fun plain(html: String) = html
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ").trim()
    }
}
