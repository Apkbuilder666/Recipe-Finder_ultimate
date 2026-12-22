package com.family.recipefinder.data.gemini

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.coroutines.executeAsync

data class GeminiModel(val id: String, val name: String)

/**
 * Talks to the Gemini API over REST. Google has no supported Android SDK that takes a plain API key,
 * and recommends the Interactions API for new projects.
 */
class GeminiClient(
    private val apiKey: () -> String,
    baseUrl: String,
    private val http: OkHttpClient = defaultHttp(),
    private val retryDelaysMillis: List<Long> = listOf(1_000, 3_000),
) {
    private val base = baseUrl.toHttpUrl()

    /**
     * Returns the model's text, which should be JSON matching [schema].
     *
     * Models differ in how complex a schema they accept. When one refuses the request, or when [enforceSchema] is off,
     * the schema goes into the instructions instead, so the caller must check the answer either way.
     */
    suspend fun generateJson(
        model: String,
        instruction: String,
        input: String,
        schema: JsonObject,
        enforceSchema: Boolean = true,
    ): String {
        if (enforceSchema) {
            try {
                return generate(model, instruction, input, schema)
            } catch (_: FormatRefusedException) {
                // Fall through and ask without it.
            }
        }
        val described = "$instruction\nReply with one JSON object and nothing else: no code fence, no comments. JSON schema: $schema"
        return try {
            generate(model, described, input, schema = null)
        } catch (e: FormatRefusedException) {
            throw e.reason
        }
    }

    private class FormatRefusedException(val reason: GeminiException) : Exception(reason)

    private suspend fun generate(model: String, instruction: String, input: String, schema: JsonObject?): String {
        val body = buildJsonObject {
            put("model", model)
            put("system_instruction", instruction)
            put("input", input)
            // Nothing is kept on Google's servers for later turns.
            put("store", false)
            if (schema != null) {
                putJsonObject("response_format") {
                    put("type", "text")
                    put("mime_type", "application/json")
                    put("schema", schema)
                }
            }
        }
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegments("v1beta/interactions").build())
            .header("Api-Revision", API_REVISION)
            .post(body.toString().toRequestBody(JSON_TYPE))
        val response = execute(request)
        return parsing { extractText(response) }
    }

    /** All models that this key can use for writing text, in the order that Google lists them. */
    suspend fun listModels(): List<GeminiModel> {
        val models = mutableListOf<GeminiModel>()
        var pageToken: String? = null
        do {
            val url = base.newBuilder().addPathSegments("v1beta/models").addQueryParameter("pageSize", "1000")
            pageToken?.let { url.addQueryParameter("pageToken", it) }
            val response = try {
                execute(Request.Builder().url(url.build()))
            } catch (e: FormatRefusedException) {
                throw e.reason
            }
            pageToken = parsing {
                val page = Json.parseToJsonElement(response).jsonObject
                models += textModels(page)
                page.string("nextPageToken")?.takeIf { it.isNotEmpty() }
            }
        } while (pageToken != null)
        if (models.isEmpty()) throw GeminiException(AppError.BAD_RESPONSE, "No usable models listed")
        return models.distinctBy { it.id }
    }

    private suspend fun execute(request: Request.Builder): String {
        val key = apiKey()
        if (key.isBlank()) throw GeminiException(AppError.KEY_MISSING)
        // A header, not a query parameter, so that the key never ends up in a logged URL.
        val authorised = request.header("x-goog-api-key", key).build()
        var attempt = 0
        while (true) {
            val failure = try {
                val response = http.newCall(authorised).executeAsync()
                val (status, text) = withContext(Dispatchers.IO) { response.use { it.code to it.body.string() } }
                if (status in 200..299) return text
                val refusal = GeminiException(GeminiErrors.fromHttp(status, text), GeminiErrors.detail(status, text).replace(key, "[key]"))
                if (GeminiErrors.mayBeAboutFormat(status, text)) throw FormatRefusedException(refusal)
                refusal
            } catch (e: IOException) {
                GeminiException(GeminiErrors.fromIo(e), e.javaClass.simpleName, e)
            }
            if (failure.error != AppError.SERVICE_BUSY || attempt >= retryDelaysMillis.size) throw failure
            delay(retryDelaysMillis[attempt++])
        }
    }

    companion object {
        private const val API_REVISION = "2026-05-20"
        private val JSON_TYPE = "application/json".toMediaType()

        // Models with these words in their id speak, draw or act rather than write text.
        private val NOT_TEXT = listOf(
            "image", "tts", "audio", "live", "embedding", "robotics", "computer-use", "translate", "transcribe", "video",
        )

        private fun defaultHttp() = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(75, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()

        internal fun extractText(body: String): String {
            val root = Json.parseToJsonElement(body).jsonObject
            if (root.string("status") != "completed") {
                throw GeminiException(AppError.BAD_RESPONSE, "Interaction status: ${root.string("status")}")
            }
            val text = root["steps"]?.jsonArray.orEmpty()
                .map { it.jsonObject }
                .filter { it.string("type") == "model_output" }
                .flatMap { it["content"]?.jsonArray.orEmpty() }
                .map { it.jsonObject }
                .filter { it.string("type") == "text" }
                .joinToString("") { it.string("text").orEmpty() }
            if (text.isBlank()) throw GeminiException(AppError.BAD_RESPONSE, "No text in the answer")
            return text
        }

        internal fun textModels(page: JsonObject): List<GeminiModel> =
            page["models"]?.jsonArray.orEmpty().map { it.jsonObject }.mapNotNull { model ->
                val id = model.string("name")?.removePrefix("models/") ?: return@mapNotNull null
                val methods = model["supportedGenerationMethods"]?.jsonArray.orEmpty()
                    .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                val writesText = id.startsWith("gemini") && "generateContent" in methods && NOT_TEXT.none { it in id }
                if (writesText) GeminiModel(id, model.string("displayName") ?: id) else null
            }

        private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

        /** Turns any surprise in the JSON's shape into [AppError.BAD_RESPONSE]. */
        private inline fun <T> parsing(block: () -> T): T = try {
            block()
        } catch (e: IllegalArgumentException) { // Includes SerializationException
            throw GeminiException(AppError.BAD_RESPONSE, "The reply had an unexpected shape", e)
        }
    }
}
