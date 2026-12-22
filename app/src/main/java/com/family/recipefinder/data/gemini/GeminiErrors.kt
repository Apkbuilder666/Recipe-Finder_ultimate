package com.family.recipefinder.data.gemini

import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Maps Gemini failures to [AppError].
 *
 * Two body shapes are in use. The Interactions API documents
 * `{"error":{"code":"model_not_found","message":"…"}}`, but failures caught before it (such as a bad key)
 * use the older `{"error":{"code":400,"status":"INVALID_ARGUMENT","details":[…]}}`, sometimes inside an array.
 */
internal object GeminiErrors {

    fun fromHttp(httpStatus: Int, body: String): AppError {
        val error = errorObject(body)
        val code = error?.code().orEmpty()
        val message = (error?.get("message") as? JsonPrimitive)?.contentOrNull.orEmpty().lowercase()
        val details = error?.get("details")?.toString().orEmpty()

        return when {
            code in BLOCKED_CODES -> AppError.BLOCKED

            "API_KEY_INVALID" in details || httpStatus == 401 || code == "authentication" ||
                "api key not valid" in message || "api key expired" in message || "reported as leaked" in message ->
                AppError.KEY_INVALID

            httpStatus == 404 || code == "model_not_found" -> AppError.MODEL_UNAVAILABLE

            // A free-tier limit of zero means that the model is for paid keys only.
            httpStatus == 429 && ZERO_LIMIT.containsMatchIn(message) -> AppError.BILLING_NEEDED
            httpStatus == 429 && (code == "quota_exceeded" || "PerDay" in details || "per day" in message) ->
                AppError.QUOTA_EXCEEDED
            httpStatus == 429 -> AppError.RATE_LIMITED

            httpStatus == 402 || httpStatus == 403 || code == "failed_precondition" -> AppError.BILLING_NEEDED
            httpStatus == 400 && "model" in message -> AppError.MODEL_UNAVAILABLE
            httpStatus == 408 || httpStatus == 504 -> AppError.TIMEOUT
            httpStatus >= 500 -> AppError.SERVICE_BUSY
            else -> AppError.UNKNOWN
        }
    }

    /** What Google said, e.g. "HTTP 400 · invalid_request · Schema is too complex". */
    fun detail(httpStatus: Int, body: String): String {
        val error = errorObject(body)
        val message = (error?.get("message") as? JsonPrimitive)?.contentOrNull?.replace(Regex("\\s+"), " ")?.take(MAX_DETAIL)
        return listOfNotNull("HTTP $httpStatus", error?.code()?.takeIf { it.isNotEmpty() }, message).joinToString(" · ")
    }

    /** Whether a refusal could be about the output format, which not every model accepts. */
    fun mayBeAboutFormat(httpStatus: Int, body: String): Boolean {
        val code = errorObject(body)?.code().orEmpty()
        return httpStatus == 400 && code != "failed_precondition" && fromHttp(httpStatus, body).let {
            it != AppError.KEY_INVALID && it != AppError.BLOCKED
        }
    }

    fun fromIo(e: IOException): AppError =
        if (e is InterruptedIOException) AppError.TIMEOUT else AppError.NO_INTERNET

    private fun errorObject(body: String): JsonObject? = try {
        val root = Json.parseToJsonElement(body)
        val holder = if (root is JsonArray) root.firstOrNull() else root
        (holder as? JsonObject)?.get("error") as? JsonObject
    } catch (_: SerializationException) {
        null
    }

    /** The string code, or the older `status` when `code` is only the HTTP number. */
    private fun JsonObject.code(): String {
        val code = get("code") as? JsonPrimitive
        val value = if (code?.isString == true) code else get("status") as? JsonPrimitive
        return value?.contentOrNull.orEmpty().lowercase()
    }

    private const val MAX_DETAIL = 300
    private val ZERO_LIMIT = Regex("""limit: 0(?![\d.])""")
    private val BLOCKED_CODES =
        setOf("safety", "recitation", "language", "prohibited_content", "spii", "blocklist", "content_blocked")
}
