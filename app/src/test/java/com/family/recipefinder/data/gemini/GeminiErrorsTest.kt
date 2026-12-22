package com.family.recipefinder.data.gemini

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiErrorsTest {

    private fun assertError(expected: AppError, status: Int, code: String, message: String = "x") =
        assertEquals("$status $code", expected, GeminiErrors.fromHttp(status, """{"error":{"code":"$code","message":"$message"}}"""))

    @Test
    fun `documented Interactions API codes`() {
        assertError(AppError.KEY_INVALID, 401, "authentication")
        assertError(AppError.BILLING_NEEDED, 402, "payment_required")
        assertError(AppError.BILLING_NEEDED, 403, "permission_denied")
        assertError(AppError.BILLING_NEEDED, 400, "failed_precondition")
        assertError(AppError.MODEL_UNAVAILABLE, 404, "model_not_found")
        assertError(AppError.RATE_LIMITED, 429, "rate_limit_exceeded")
        assertError(AppError.RATE_LIMITED, 429, "too_many_requests")
        assertError(AppError.QUOTA_EXCEEDED, 429, "quota_exceeded")
        assertError(AppError.SERVICE_BUSY, 500, "api_error")
        assertError(AppError.SERVICE_BUSY, 503, "service_unavailable")
        assertError(AppError.TIMEOUT, 504, "deadline_exceeded")
        assertError(AppError.BLOCKED, 400, "safety")
        assertError(AppError.BLOCKED, 400, "prohibited_content")
        assertError(AppError.UNKNOWN, 400, "invalid_request", "Unknown field")
        assertError(AppError.MODEL_UNAVAILABLE, 400, "invalid_request", "Model gemini-x does not support this")
        assertError(AppError.KEY_INVALID, 403, "permission_denied", "Your API key was reported as leaked. Please use another API key.")
    }

    /** Copied from the live service, which wraps this older shape in an array. */
    @Test
    fun `bad key as really returned`() {
        val error = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT",
            "details":[{"@type":"type.googleapis.com/google.rpc.ErrorInfo","reason":"API_KEY_INVALID","domain":"googleapis.com"}]}}"""
        assertEquals(AppError.KEY_INVALID, GeminiErrors.fromHttp(400, error))
        assertEquals(AppError.KEY_INVALID, GeminiErrors.fromHttp(400, "[$error]"))
    }

    @Test
    fun `older quota bodies tell daily, per-minute and paid-only limits apart`() {
        fun body(message: String, quotaId: String) =
            """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","message":"$message","details":[{"violations":[{"quotaId":"$quotaId"}]}]}}"""
        assertEquals(AppError.QUOTA_EXCEEDED, GeminiErrors.fromHttp(429, body("limit: 20", "RequestsPerDayPerProjectPerModel-FreeTier")))
        assertEquals(AppError.RATE_LIMITED, GeminiErrors.fromHttp(429, body("limit: 10", "RequestsPerMinutePerProjectPerModel-FreeTier")))
        assertEquals(AppError.BILLING_NEEDED, GeminiErrors.fromHttp(429, body("limit: 0, model: x", "RequestsPerDayPerProjectPerModel-FreeTier")))
    }

    @Test
    fun `bodies that are not JSON still map by status`() {
        assertEquals(AppError.SERVICE_BUSY, GeminiErrors.fromHttp(502, "<html>Bad gateway</html>"))
        assertEquals(AppError.MODEL_UNAVAILABLE, GeminiErrors.fromHttp(404, ""))
        assertEquals(AppError.RATE_LIMITED, GeminiErrors.fromHttp(429, "[]"))
        assertEquals(AppError.UNKNOWN, GeminiErrors.fromHttp(418, """{"error":"teapot"}"""))
    }

    @Test
    fun `network failures`() {
        assertEquals(AppError.NO_INTERNET, GeminiErrors.fromIo(UnknownHostException()))
        assertEquals(AppError.NO_INTERNET, GeminiErrors.fromIo(ConnectException()))
        assertEquals(AppError.TIMEOUT, GeminiErrors.fromIo(SocketTimeoutException()))
    }
}
