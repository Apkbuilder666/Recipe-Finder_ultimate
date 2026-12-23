package com.family.recipefinder.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.family.recipefinder.TestData
import com.family.recipefinder.TestData.answer
import com.family.recipefinder.TestData.interaction
import com.family.recipefinder.TestData.recipeJson
import com.family.recipefinder.data.ApiKeyRepository
import com.family.recipefinder.data.FavouritesRepository
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.PantryRepository
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiClient
import com.family.recipefinder.data.gemini.GeminiModel
import com.family.recipefinder.data.local.RecipeDatabase
import com.family.recipefinder.model.Diet
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.ui.pantry.PantryViewModel
import com.family.recipefinder.ui.settings.SettingsViewModel
import com.family.recipefinder.ui.suggestions.SuggestionsState
import com.family.recipefinder.ui.suggestions.SuggestionsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** View models with the real Room database and a fake Gemini server, on Android 8.0 and a recent version. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], application = Application::class)
class ViewModelTest {

    private val server = MockWebServer()
    private lateinit var db: RecipeDatabase
    private lateinit var pantry: PantryRepository
    private lateinit var models: ModelRepository
    private lateinit var suggestions: SuggestionRepository

    private lateinit var keys: ApiKeyRepository

    private fun newKeys(builtIn: String) = ApiKeyRepository(
        ApplicationProvider.getApplicationContext<Application>().getSharedPreferences(ApiKeyRepository.PREFS_NAME, 0),
        builtIn,
    )

    @Before
    fun setUp() {
        keys = newKeys("built-in")
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RecipeDatabase::class.java).build()
        val client = GeminiClient(keys::current, server.url("/").toString(), retryDelaysMillis = emptyList())
        pantry = PantryRepository(db.ingredients(), db.settings())
        models = ModelRepository(client, db.settings())
        suggestions = SuggestionRepository(client)
    }

    @After
    fun tearDown() {
        db.close()
        server.close()
        Dispatchers.resetMain()
    }

    private fun run(block: suspend () -> Unit) = runBlocking { withTimeout(20_000) { block() } }

    private fun enqueue(vararg titles: String) =
        server.enqueue(MockResponse(body = interaction(answer(*titles.map { recipeJson(it) }.toTypedArray()))))

    private suspend fun SuggestionsViewModel.settled() = state.first { it != SuggestionsState.Loading }

    @Test
    fun `selection and preferences are remembered`() = run {
        val first = PantryViewModel(pantry)
        first.onQueryChange("tomato, dragon fruit, on")
        assertEquals("on", first.queryText)
        first.pick("Onion")
        first.state.first { it.selected == setOf("Tomato", "Dragon fruit", "Onion") }
        first.toggle("Tomato")
        first.setPreferences(Preferences(diet = Diet.VEG, servings = 2, allergies = listOf("Nuts")))

        val later = PantryViewModel(pantry).state.first { it.selected == setOf("Dragon fruit", "Onion") && it.preferences.servings == 2 }
        assertEquals("Your items", later.groups.first().title)
        assertEquals("Veg · Indian · Serves 2 · No nuts", later.preferences.summary)
    }

    @Test
    fun `added ingredients stay when unticked, until they are removed`() = run {
        val first = PantryViewModel(pantry)
        first.onQueryChange("dragon fruit, okra, tomato,")
        first.state.first { it.selected == setOf("Dragon fruit", "Okra", "Tomato") }
        listOf("Dragon fruit", "Okra", "Tomato").forEach(first::toggle)
        first.state.first { it.selected.isEmpty() }

        val later = PantryViewModel(pantry)
        val state = later.state.first { it.loaded }
        assertEquals(listOf("Dragon fruit"), state.groups.first { it.title == "Your items" }.names)
        assertTrue("Okra" in state.groups.first { it.title == "Vegetables" }.names)
        assertEquals("Standard chips are not added ones", setOf("Dragon fruit", "Okra"), state.added)

        later.forget("Dragon fruit")
        later.state.first { it.added == setOf("Okra") && it.groups.none { group -> group.title == "Your items" } }
    }

    @Test
    fun `search, different dishes, and coming back after the app was closed`() = run {
        pantry.select("Rice")
        val saved = SavedStateHandle()
        val vm = SuggestionsViewModel(suggestions, pantry, models, saved)
        enqueue("A", "B", "C")
        vm.search()
        assertEquals(listOf("A", "B", "C"), (vm.settled() as SuggestionsState.Ready).recipes.map { it.title })

        enqueue("A", "D", "E", "F")
        vm.showDifferent()
        val second = vm.settled() as SuggestionsState.Ready
        assertEquals(listOf("D", "E", "F"), second.recipes.map { it.title })

        assertEquals(second, SuggestionsViewModel(suggestions, pantry, models, saved).state.value)
    }

    @Test
    fun `failure is shown and trying again works`() = run {
        pantry.select("Rice")
        val vm = SuggestionsViewModel(suggestions, pantry, models, SavedStateHandle())
        server.enqueue(MockResponse(code = 429, body = """{"error":{"code":"quota_exceeded","message":"x"}}"""))
        vm.search()
        assertEquals(SuggestionsState.Failed(AppError.QUOTA_EXCEEDED, "gemini-3.5-flash-lite · HTTP 429 · quota_exceeded · x"), vm.settled())
        enqueue("A", "B", "C")
        vm.showDifferent()
        assertTrue(vm.settled() is SuggestionsState.Ready)
    }

    @Test
    fun `an empty pantry asks for ingredients, not Gemini`() = run {
        val vm = SuggestionsViewModel(suggestions, pantry, models, SavedStateHandle())
        vm.search()
        assertEquals(SuggestionsState.Empty, vm.settled())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `the chosen model is used and remembered`() = run {
        assertEquals(ModelRepository.DEFAULT, models.chosen.first())
        models.choose(GeminiModel("gemini-helium", "Gemini Helium"))
        assertEquals(GeminiModel("gemini-helium", "Gemini Helium"), models.chosen.first())
        pantry.select("Rice")
        enqueue("A", "B", "C")
        SuggestionsViewModel(suggestions, pantry, models, SavedStateHandle()).apply { search() }.settled()
        assertTrue("\"model\":\"gemini-helium\"" in server.takeRequest().body!!.utf8())
    }

    @Test
    fun `a key typed in Settings is used at once, remembered and removable`() = run {
        val list = """{"models":[{"name":"models/gemini-helium","displayName":"H","supportedGenerationMethods":["generateContent"]}]}"""
        repeat(3) { server.enqueue(MockResponse(body = list)) }
        val vm = SettingsViewModel(models, keys)
        vm.state.first { it.models.isNotEmpty() && it.ownKeyEnding == null }
        assertEquals("built-in", server.takeRequest().headers["x-goog-api-key"])

        assertTrue(vm.saveKey(" AQ.test-key-for-unit\ntests-1234 "))
        vm.state.first { it.models.isNotEmpty() && it.ownKeyEnding == "1234" }
        assertEquals("AQ.test-key-for-unittests-1234", server.takeRequest().headers["x-goog-api-key"])
        assertEquals("AQ.test-key-for-unittests-1234", newKeys("").current())

        vm.removeKey()
        vm.state.first { it.models.isNotEmpty() && it.ownKeyEnding == null }
        assertEquals("built-in", server.takeRequest().headers["x-goog-api-key"])
        assertEquals("", newKeys("").current())
    }

    @Test
    fun `text that cannot be a key is refused and the old key stays`() {
        assertTrue(keys.save("a-perfectly-good-test-key"))
        listOf("", "short", "a key with ünusual létters inside it", "🔑".repeat(20)).forEach { assertFalse(it, keys.save(it)) }
        assertEquals("a-perfectly-good-test-key", keys.current())
    }

    @Test
    fun `favourites keep the whole recipe, once`() = run {
        val favourites = FavouritesRepository(db.favourites())
        favourites.save(TestData.curdRice)
        favourites.save(TestData.curdRice)
        assertEquals(listOf(TestData.curdRice), favourites.favourites.first())
        favourites.remove(TestData.curdRice.id)
        assertTrue(favourites.favourites.first().isEmpty())
    }
}
