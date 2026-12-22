package com.family.recipefinder.ui.suggestions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.PantryRepository
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiException
import com.family.recipefinder.model.Recipe
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

sealed interface SuggestionsState {
    data object Empty : SuggestionsState
    data object Loading : SuggestionsState
    data class Ready(val recipes: List<Recipe>) : SuggestionsState
    data class Failed(val error: AppError, val detail: String? = null) : SuggestionsState
}

/** Shared by the Suggestions and Recipe screens. Results survive Android closing the app in the background. */
class SuggestionsViewModel(
    private val suggestions: SuggestionRepository,
    private val pantry: PantryRepository,
    private val models: ModelRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(restore())
    val state: StateFlow<SuggestionsState> = _state.asStateFlow()

    private var shown = saved.get<ArrayList<String>>(SHOWN).orEmpty().toSet()
    private var round = saved.get<Int>(ROUND) ?: 0
    private var job: Job? = null

    /** A fresh search from the Pantry. */
    fun search() {
        shown = emptySet()
        round = 0
        load()
    }

    /** Also used by "Try again": what has been shown is only recorded after a success. */
    fun showDifferent() = load()

    fun recipe(id: String): Recipe? = (state.value as? SuggestionsState.Ready)?.recipes?.find { it.id == id }

    private fun load() {
        job?.cancel()
        _state.value = SuggestionsState.Loading
        saved.remove<String>(RECIPES)
        job = viewModelScope.launch {
            val ingredients = pantry.selected.first()
            if (ingredients.isEmpty()) {
                _state.value = SuggestionsState.Empty
                return@launch
            }
            val model = models.chosen.first().id
            _state.value = try {
                val result = suggestions.suggest(
                    model = model,
                    ingredients = ingredients,
                    preferences = pantry.preferences.first(),
                    alreadyShown = shown,
                    round = round,
                )
                shown = shown + result.recipes.map { SuggestionRepository.titleKey(it.title) }
                round = result.nextRound
                saved[RECIPES] = Json.encodeToString(result.recipes)
                saved[SHOWN] = ArrayList(shown)
                saved[ROUND] = round
                SuggestionsState.Ready(result.recipes)
            } catch (e: GeminiException) {
                SuggestionsState.Failed(e.error, listOfNotNull(model, e.detail).joinToString(" · "))
            }
        }
    }

    private fun restore(): SuggestionsState =
        saved.get<String>(RECIPES)?.let { SuggestionsState.Ready(Json.decodeFromString(it)) } ?: SuggestionsState.Empty

    private companion object {
        const val RECIPES = "recipes"
        const val SHOWN = "shown"
        const val ROUND = "round"
    }
}
