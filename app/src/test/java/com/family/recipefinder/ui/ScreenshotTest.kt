package com.family.recipefinder.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.family.recipefinder.TestData
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiModel
import com.family.recipefinder.data.photo.CommonsPhoto
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.data.photo.PhotoResult
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.favourites.FavouritesScreen
import com.family.recipefinder.ui.pantry.PantryScreen
import com.family.recipefinder.ui.pantry.PantryViewModel
import com.family.recipefinder.ui.pantry.PreferencesContent
import com.family.recipefinder.ui.recipe.EXPERIMENTAL_NOTE
import com.family.recipefinder.ui.recipe.RecipeScreen
import com.family.recipefinder.ui.settings.SettingsScreen
import com.family.recipefinder.ui.settings.SettingsState
import com.family.recipefinder.ui.suggestions.SuggestionsScreen
import com.family.recipefinder.ui.suggestions.SuggestionsState
import com.family.recipefinder.ui.theme.RecipeFinderTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Draws every screen at the size of the design (390 x 844) into app/build/screenshots, and checks that small screens scroll. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w390dp-h844dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) = rule.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) { RecipeFinderTheme(dark, content) }
    }

    private fun shoot(name: String) = rule.onRoot().captureRoboImage("build/screenshots/$name.png")

    /** No photo unless a test sets one, so that the first screenshots stay comparable with the design. */
    private var photo: PhotoResult = PhotoResult.NotFound
    private val photos = object : DishPhotos {
        override fun peek(recipe: Recipe) = photo
        override suspend fun find(recipe: Recipe, keep: Boolean) = photo
    }

    private fun usePhoto() {
        val bitmap = Bitmap.createBitmap(960, 640, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF9C6B3F.toInt()) }
        photo = PhotoResult.Found(CommonsPhoto("Tomato Pappu", "", "", "A. Photographer", "CC BY-SA 4.0"), bitmap)
    }

    private val selected = listOf("Tomato", "Onion", "Rice", "Toor dal", "Curd")

    @Composable
    private fun Pantry(selected: List<String> = this.selected, query: String = "") = PantryScreen(
        PantryViewModel.pantryState(query, false, emptySet(), selected, Preferences()), query, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
    )

    @Composable
    private fun Suggestions(state: SuggestionsState = SuggestionsState.Ready(TestData.recipes)) = SuggestionsScreen(state, photos, {}, {}, {}, {})

    @Composable
    private fun Recipe(saved: Boolean = false) =
        RecipeScreen(TestData.tomatoPappu, photos, saved, if (saved) "Favourites" else "Suggestions", {}, {})

    private val models = listOf(ModelRepository.DEFAULT, GeminiModel("gemini-helium", "Gemini Helium"))

    @Test fun pantry() { show { Pantry() }; shoot("pantry") }
    @Test fun pantryDark() { show(dark = true) { Pantry() }; shoot("pantry_dark") }
    @Test fun pantryTyping() { show { Pantry(query = "to") }; shoot("pantry_typing") }
    @Test fun pantryEmpty() { show { Pantry(selected = emptyList()) }; shoot("pantry_empty") }
    @Test fun suggestions() { show { Suggestions() }; shoot("suggestions") }
    @Test fun suggestionsDark() { show(dark = true) { Suggestions() }; shoot("suggestions_dark") }
    @Test fun recipeDark() { show(dark = true) { Recipe() }; shoot("recipe_dark") }
    @Test fun settings() { show { SettingsScreen(SettingsState(models = models, loading = false), {}, {}, {}, { true }, {}) }; shoot("settings") }
    @Test fun favourites() { show { FavouritesScreen(TestData.recipes, photos, {}, {}) }; shoot("favourites") }
    @Test fun favouritesEmpty() { show { FavouritesScreen(emptyList(), photos, {}, {}) }; shoot("favourites_empty") }
    @Test fun error() { show { Suggestions(SuggestionsState.Failed(AppError.NO_INTERNET)) }; shoot("error_internet") }
    @Test fun errorModelDark() { show(dark = true) { Suggestions(SuggestionsState.Failed(AppError.MODEL_UNAVAILABLE, "gemini-x · HTTP 404 · model_not_found · The model was not found.")) }; shoot("error_model_dark") }

    @Test
    fun recipe() {
        show { Recipe() }
        rule.onNodeWithText("Toor dal, 1 cup").performClick()
        shoot("recipe")
    }

    @Test
    fun settingsOffline() {
        show { SettingsScreen(SettingsState(loading = false, error = AppError.NO_INTERNET), {}, {}, {}, { true }, {}) }
        shoot("settings_offline")
    }

    @Test
    fun photosWithCredit() {
        usePhoto()
        show { Recipe() }
        rule.onNodeWithContentDescription("Photo of Tomato Pappu").assertIsDisplayed()
        rule.onNodeWithText("Photo: A. Photographer · CC BY-SA 4.0 · Wikimedia Commons").assertIsDisplayed()
        shoot("recipe_photo")
    }

    @Test
    @Config(sdk = [26, 36], qualifiers = "w320dp-h480dp-hdpi")
    fun smallCardsWithPhotosScroll() {
        usePhoto()
        show(fontScale = 1.3f) { Suggestions() }
        rule.onNodeWithText("Show different dishes").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun pantryRemoving() {
        val state = PantryViewModel.pantryState("", false, setOf("Dragon fruit", "Okra"), selected + "Okra", Preferences(), removing = true)
        show { PantryScreen(state, "", {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
        shoot("pantry_removing")
    }

    @Test
    fun settingsKey() {
        show(dark = true) { SettingsScreen(SettingsState(models = models, loading = false, ownKeyEnding = "x7Qk"), {}, {}, {}, { false }, {}) }
        shoot("settings_key_dark")
        rule.onNodeWithContentDescription("Paste a new key").performTextInput("too short")
        rule.onNodeWithText("Save key").performClick()
        rule.onNodeWithText("That doesn't look like a Gemini key", substring = true).assertIsDisplayed()
    }

    @Test
    fun missingKey() {
        show { SettingsScreen(SettingsState(loading = false, error = AppError.KEY_MISSING), {}, {}, {}, { true }, {}) }
        shoot("settings_no_key")
    }

    @Test
    fun loading() {
        rule.mainClock.autoAdvance = false
        show { Suggestions(SuggestionsState.Loading) }
        rule.mainClock.advanceTimeBy(900)
        shoot("loading")
    }

    @Test
    @Config(qualifiers = "w390dp-h1100dp-xhdpi")
    fun preferences() {
        show { PreferencesContent(Preferences(allergies = listOf("Nuts")), {}, {}) }
        shoot("preferences")
    }

    @Test
    fun savedRecipesKeepTheExperimentalWarning() {
        show { Recipe(saved = true) }
        rule.onNodeWithText("Experimental").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(EXPERIMENTAL_NOTE).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Remove from favourites").assertIsDisplayed()
        shoot("recipe_saved")
    }

    // A very small phone with large text

    @Test
    @Config(sdk = [26, 36], qualifiers = "w320dp-h480dp-hdpi")
    fun smallPantryScrolls() {
        show(fontScale = 1.3f) { Pantry() }
        shoot("small_pantry")
        rule.onNodeWithText("Tamarind").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Find recipes · 5 items").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [26, 36], qualifiers = "w320dp-h480dp-hdpi")
    fun smallSuggestionsScroll() {
        show(fontScale = 1.3f) { Suggestions() }
        rule.onNodeWithText("Show different dishes").performScrollTo().assertIsDisplayed()
        shoot("small_suggestions_end")
    }

    @Test
    @Config(sdk = [26, 36], qualifiers = "w320dp-h480dp-hdpi")
    fun smallRecipeScrolls() {
        show(fontScale = 1.3f) { Recipe() }
        rule.onNodeWithText(TestData.tomatoPappu.steps.last()).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Save to favourites").assertIsDisplayed()
        shoot("small_recipe_end")
    }
}
