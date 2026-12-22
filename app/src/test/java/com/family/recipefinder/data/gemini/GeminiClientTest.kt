package com.family.recipefinder.data.gemini

import com.family.recipefinder.TestData.answer
import com.family.recipefinder.TestData.interaction
import com.family.recipefinder.TestData.recipeJson
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.model.Extras
import com.family.recipefinder.model.Preferences
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The client and the suggestion rules against a fake Gemini server. */
class GeminiClientTest {

    private val server = MockWebServer()
    private lateinit var client: GeminiClient
    private lateinit var repository: SuggestionRepository

    @Before
    fun setUp() {
        server.start()
        client = client("test-key")
        repository = SuggestionRepository(client)
    }

    @After
    fun tearDown() = server.close()

    private fun client(key: String) = GeminiClient(
        { key },
        server.url("/").toString(),
        OkHttpClient.Builder().readTimeout(400, TimeUnit.MILLISECONDS).build(),
        retryDelaysMillis = listOf(1, 1),
    )

    private fun enqueue(body: String, status: Int = 200) = server.enqueue(MockResponse(code = status, body = body))

    private fun suggest(preferences: Preferences = Preferences(), shown: Set<String> = emptySet(), round: Int = 0) = runBlocking {
        repository.suggest("gemini-3.5-flash-lite", listOf("Rice", "Curd"), preferences, shown, round)
    }

    private fun errorOf(block: suspend () -> Unit): AppError = try {
        runBlocking { block() }
        throw AssertionError("Expected a GeminiException")
    } catch (e: GeminiException) {
        e.error
    }

    private val threeDishes = interaction(answer(recipeJson("Curd Rice"), recipeJson("Pulihora"), recipeJson("Dosa")))

    @Test
    fun `sends the documented request with only ingredients and preferences`() {
        enqueue(threeDishes)
        val result = suggest(Preferences(allergies = listOf("Nuts"), maxMinutes = 30), shown = setOf("secretdish"))
        assertEquals(listOf("Curd Rice", "Pulihora", "Dosa"), result.recipes.map { it.title })

        val request = server.takeRequest()
        assertEquals("/v1beta/interactions", request.url.encodedPath)
        assertNull("The key must not be in the URL", request.url.query)
        assertEquals("test-key", request.headers["x-goog-api-key"])
        assertEquals("2026-05-20", request.headers["Api-Revision"])
        val text = request.body!!.utf8()
        val body = Json.parseToJsonElement(text).jsonObject
        assertEquals(setOf("model", "system_instruction", "input", "store", "response_format"), body.keys)
        assertFalse(body.getValue("store").jsonPrimitive.boolean)
        assertEquals("application/json", body.getValue("response_format").jsonObject.getValue("mime_type").jsonPrimitive.content)
        assertEquals(
            """
            Ingredients: Rice, Curd
            Cuisine: Indian
            Time: at most 30 minutes in total
            Servings: 4
            Allergies: Nuts
            Extra ingredients: at most 2 per dish that are not listed. Spices count, so leave out optional ones.
            """.trimIndent(),
            body.getValue("input").jsonPrimitive.content,
        )
        assertFalse("Dishes already shown stay on the phone", "secretdish" in text)
    }

    @Test
    fun `asks once more when too few dishes fit, and keeps what it has`() {
        enqueue(interaction(answer(recipeJson("Curd Rice"), recipeJson("Slow Stew", minutes = 200))))
        enqueue(interaction(answer(recipeJson("Curd rice"), recipeJson("Pulihora"), recipeJson("Dosa"))))
        val result = suggest(Preferences(maxMinutes = 30))
        assertEquals(listOf("Curd Rice", "Pulihora", "Dosa"), result.recipes.map { it.title })
        assertEquals(2, result.nextRound)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a failed second request does not lose the first dishes`() {
        enqueue(interaction(answer(recipeJson("Curd Rice"))))
        enqueue("""{"error":{"code":"quota_exceeded","message":"x"}}""", 429)
        assertEquals(listOf("Curd Rice"), suggest().recipes.map { it.title })
    }

    @Test
    fun `asks without the schema when a model refuses it`() {
        enqueue("""{"error":{"code":"invalid_request","message":"The schema for this model produces a constraint that has too many states."}}""", 400)
        enqueue(interaction("Here you go:\n```json\n" + answer(recipeJson("Curd Rice"), recipeJson("Pulihora"), recipeJson("Dosa")) + "\n```"))
        assertEquals(3, suggest().recipes.size)
        assertTrue("response_format" in server.takeRequest().body!!.utf8())
        val second = server.takeRequest().body!!.utf8()
        assertFalse("response_format" in second)
        assertTrue("in_pantry" in second)
    }

    @Test
    fun `a refusal that is not about the format is reported with Google's words`() {
        repeat(2) { enqueue("""{"error":{"code":"invalid_request","message":"Something odd about test-key"}}""", 400) }
        try {
            suggest()
            throw AssertionError("Expected a failure")
        } catch (e: GeminiException) {
            assertEquals("HTTP 400 · invalid_request · Something odd about [key]", e.detail)
        }
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a bad key is not asked twice`() {
        enqueue("""{"error":{"code":400,"status":"INVALID_ARGUMENT","message":"API key not valid. Please pass a valid API key."}}""", 400)
        assertEquals(AppError.KEY_INVALID, errorOf { suggest() })
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `the schema has none of the bounds that multiply its size`() {
        val schema = RecipePrompt.SCHEMA.toString()
        listOf("minItems", "maxItems", "minimum", "maximum").forEach { assertFalse(it, it in schema) }
    }

    @Test
    fun `items the cook has are not missing, whatever the model says`() {
        val everythingWrong = listOf("Cooked rice" to false, "Fresh curd (thick)" to false, "Salt" to false, "Turmeric, salt and oil" to false)
        enqueue(interaction(answer(*Array(3) { recipeJson("Dish $it", ingredients = everythingWrong) })))
        assertEquals(List(3) { emptyList<String>() }, suggest(Preferences(extras = Extras.ONLY_MINE)).recipes.map { it.missing })
    }

    @Test
    fun `when every dish needs more extras, the closest are shown, but never for only my items`() {
        fun needing(count: Int) = recipeJson("Needs $count", ingredients = List(count) { "Spice ${'a' + it}" to false })
        repeat(4) { enqueue(interaction(answer(needing(5), needing(3), needing(4), needing(6)))) }
        assertEquals(listOf("Needs 3", "Needs 4", "Needs 5"), suggest().recipes.map { it.title })
        assertEquals(AppError.NO_MATCH, errorOf { suggest(Preferences(extras = Extras.ONLY_MINE)) })
    }

    @Test
    fun `different dishes leaves out the ones already shown`() {
        enqueue(threeDishes)
        enqueue(interaction(answer(recipeJson("Upma"), recipeJson("Pongal"), recipeJson("Idli"))))
        val result = suggest(shown = setOf("curdrice", "pulihora", "dosa"), round = 1)
        assertEquals(listOf("Upma", "Pongal", "Idli"), result.recipes.map { it.title })
    }

    @Test
    fun `never shows more than five`() {
        enqueue(interaction(answer(*Array(8) { recipeJson("Dish $it") })))
        assertEquals(5, suggest().recipes.size)
    }

    @Test
    fun `nothing fitting the preferences is not a bad response`() {
        repeat(2) { enqueue(interaction(answer(recipeJson("Pizza", ingredients = listOf("Cheese" to false))))) }
        assertEquals(AppError.NO_MATCH, errorOf { suggest(Preferences(extras = Extras.ONLY_MINE)) })
    }

    @Test
    fun `bad answers`() {
        listOf(
            "not json",
            "[]",
            "{}",
            interaction("Sorry!"),
            interaction("", status = "completed"),
            interaction(answer(recipeJson("Cut off")), status = "incomplete"),
            """{"status":"completed","steps":"odd"}""",
        ).forEach { body ->
            repeat(2) { enqueue(body) }
            assertEquals(body, AppError.BAD_RESPONSE, errorOf { suggest() })
        }
    }

    @Test
    fun `retries a busy service, then gives up`() {
        enqueue("busy", 503)
        enqueue(threeDishes)
        assertEquals(3, suggest().recipes.size)

        repeat(3) { enqueue("busy", 503) }
        assertEquals(AppError.SERVICE_BUSY, errorOf { suggest() })
        assertEquals(5, server.requestCount)
    }

    @Test
    fun `does not retry quota or model errors`() {
        enqueue("""{"error":{"code":"quota_exceeded","message":"x"}}""", 429)
        assertEquals(AppError.QUOTA_EXCEEDED, errorOf { suggest() })
        enqueue("""{"error":{"code":"model_not_found","message":"x"}}""", 404)
        assertEquals(AppError.MODEL_UNAVAILABLE, errorOf { suggest() })
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `dropped connection`() {
        server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build())
        assertEquals(AppError.NO_INTERNET, errorOf { suggest() })
    }

    @Test
    fun `slow server`() {
        server.enqueue(MockResponse.Builder().headersDelay(2, TimeUnit.SECONDS).build())
        assertEquals(AppError.TIMEOUT, errorOf { suggest() })
    }

    @Test
    fun `a missing key fails before any request`() {
        assertEquals(AppError.KEY_MISSING, errorOf { client("").listModels() })
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `lists text models from every page`() {
        fun model(id: String, name: String, method: String = "generateContent") =
            """{"name":"models/$id","displayName":"$name","supportedGenerationMethods":["$method"]}"""
        enqueue("""{"models":[${model("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite")},${model("gemini-3-image", "Image")},${model("gemini-embedding-2", "Embed", "embedContent")}],"nextPageToken":"p2"}""")
        enqueue("""{"models":[${model("gemma-4", "Gemma")},${model("gemini-helium", "Gemini Helium")},{"name":"models/gemini-odd"}]}""")

        val models = runBlocking { client.listModels() }
        assertEquals(
            listOf(GeminiModel("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite"), GeminiModel("gemini-helium", "Gemini Helium")),
            models,
        )
        assertNull(server.takeRequest().url.queryParameter("pageToken"))
        val second = server.takeRequest()
        assertEquals("p2", second.url.queryParameter("pageToken"))
        assertTrue(second.url.queryParameter("key") == null)
    }
}
