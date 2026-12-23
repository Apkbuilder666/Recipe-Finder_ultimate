package com.family.recipefinder.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.family.recipefinder.RecipeFinderApp
import com.family.recipefinder.data.photo.DishPhotos
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.ui.favourites.FavouritesScreen
import com.family.recipefinder.ui.favourites.FavouritesViewModel
import com.family.recipefinder.ui.pantry.PantryScreen
import com.family.recipefinder.ui.pantry.PantryViewModel
import com.family.recipefinder.ui.recipe.RecipeMissingScreen
import com.family.recipefinder.ui.recipe.RecipeScreen
import com.family.recipefinder.ui.settings.SettingsScreen
import com.family.recipefinder.ui.settings.SettingsViewModel
import com.family.recipefinder.ui.suggestions.SuggestionsScreen
import com.family.recipefinder.ui.suggestions.SuggestionsViewModel
import com.family.recipefinder.ui.theme.AppTheme
import kotlinx.serialization.json.Json

private object Routes {
    const val PANTRY = "pantry"
    const val SUGGESTIONS = "suggestions"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val SUGGESTED_RECIPE = "suggestions/{id}"
    const val FAVOURITE_RECIPE = "favourites/{id}"
}

private const val MOVE_MILLIS = 320

@Composable
fun RecipeFinderNavigation(app: RecipeFinderApp, nav: NavHostController = rememberNavController()) {
    // Created here, so they belong to the activity and are shared by the screens that need them.
    val suggestions: SuggestionsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SuggestionsViewModel(app.suggestions, app.pantry, app.models, createSavedStateHandle()) }
        },
    )
    val favourites: FavouritesViewModel = viewModel(factory = viewModelFactory { initializer { FavouritesViewModel(app.favourites, app.photos) } })

    NavHost(
        nav,
        startDestination = Routes.PANTRY,
        modifier = Modifier.background(AppTheme.colors.background),
        enterTransition = { fadeIn(tween(MOVE_MILLIS)) + slideInHorizontally(tween(MOVE_MILLIS)) { it / 8 } },
        exitTransition = { fadeOut(tween(MOVE_MILLIS / 2)) },
        popEnterTransition = { fadeIn(tween(MOVE_MILLIS)) },
        popExitTransition = { fadeOut(tween(MOVE_MILLIS / 2)) + slideOutHorizontally(tween(MOVE_MILLIS)) { it / 8 } },
    ) {
        // dropUnlessResumed ignores a second tap while the screen is already changing.
        composable(Routes.PANTRY) {
            val pantry: PantryViewModel = viewModel(factory = viewModelFactory { initializer { PantryViewModel(app.pantry) } })
            val state by pantry.state.collectAsStateWithLifecycle()
            PantryScreen(
                state = state,
                query = pantry.queryText,
                onQueryChange = pantry::onQueryChange,
                onSubmitQuery = pantry::submitQuery,
                onPick = pantry::pick,
                onToggle = pantry::toggle,
                onToggleExpanded = pantry::toggleExpanded,
                onForget = pantry::forget,
                onToggleRemoving = pantry::toggleRemoving,
                onPreferences = pantry::setPreferences,
                onFind = dropUnlessResumed {
                    suggestions.search()
                    nav.navigate(Routes.SUGGESTIONS)
                },
                onOpenFavourites = dropUnlessResumed { nav.navigate(Routes.FAVOURITES) },
                onOpenSettings = dropUnlessResumed { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SUGGESTIONS) {
            val state by suggestions.state.collectAsStateWithLifecycle()
            SuggestionsScreen(
                state = state,
                photos = app.photos,
                onBack = dropUnlessResumed { nav.popBackStack() },
                onOpen = { nav.navigate("suggestions/${it.id}") { launchSingleTop = true } },
                onShowDifferent = suggestions::showDifferent,
                onOpenSettings = dropUnlessResumed { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.FAVOURITES) {
            val recipes by favourites.favourites.collectAsStateWithLifecycle()
            FavouritesScreen(
                recipes = recipes,
                photos = app.photos,
                onBack = dropUnlessResumed { nav.popBackStack() },
                onOpen = { nav.navigate("favourites/${it.id}") { launchSingleTop = true } },
            )
        }
        composable(Routes.SUGGESTED_RECIPE) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            RecipeRoute(suggestions.recipe(id), app.photos, favourites, "Suggestions", dropUnlessResumed { nav.popBackStack() })
        }
        composable(Routes.FAVOURITE_RECIPE) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val saved by favourites.favourites.collectAsStateWithLifecycle()
            if (saved != null) {
                RecipeRoute(saved?.find { it.id == id }, app.photos, favourites, "Favourites", dropUnlessResumed { nav.popBackStack() })
            }
        }
        composable(Routes.SETTINGS) {
            val settings: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(app.models, app.apiKey) } })
            val state by settings.state.collectAsStateWithLifecycle()
            SettingsScreen(state, dropUnlessResumed { nav.popBackStack() }, settings::choose, settings::refresh, settings::saveKey, settings::removeKey)
        }
    }
}

@Composable
private fun RecipeRoute(found: Recipe?, photos: DishPhotos, favourites: FavouritesViewModel, backLabel: String, onBack: () -> Unit) {
    // Kept with the screen, so that removing a favourite (or rotating after that) doesn't make the open recipe vanish.
    val kept by rememberSaveable { mutableStateOf(found?.let { Json.encodeToString(it) }) }
    val recipe = found ?: kept?.let { Json.decodeFromString<Recipe>(it) }
    if (recipe == null) {
        RecipeMissingScreen(onBack)
        return
    }
    val saved by favourites.favourites.collectAsStateWithLifecycle()
    RecipeScreen(
        recipe = recipe,
        photos = photos,
        isSaved = saved.orEmpty().any { it.id == recipe.id },
        backLabel = backLabel,
        onBack = onBack,
        onSetSaved = { favourites.setSaved(recipe, it) },
    )
}
