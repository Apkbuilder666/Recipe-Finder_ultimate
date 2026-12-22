package com.family.recipefinder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiException
import com.family.recipefinder.data.gemini.GeminiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsState(
    val chosen: GeminiModel = ModelRepository.DEFAULT,
    val models: List<GeminiModel> = emptyList(),
    val loading: Boolean = true,
    val error: AppError? = null,
) {
    /** The list loaded, and the chosen model is not in it. */
    val chosenIsGone: Boolean get() = models.isNotEmpty() && models.none { it.id == chosen.id }
}

class SettingsViewModel(private val repository: ModelRepository) : ViewModel() {

    private data class Load(val models: List<GeminiModel> = emptyList(), val loading: Boolean = true, val error: AppError? = null)

    private val load = MutableStateFlow(Load())

    val state: StateFlow<SettingsState> = combine(repository.chosen, load) { chosen, load ->
        SettingsState(chosen, load.models, load.loading, load.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    init {
        refresh()
    }

    fun refresh() {
        load.value = Load()
        viewModelScope.launch {
            load.value = try {
                // The default first, then in the order that Google lists them.
                Load(repository.available().sortedByDescending { it.id == ModelRepository.DEFAULT.id }, loading = false)
            } catch (e: GeminiException) {
                Load(loading = false, error = e.error)
            }
        }
    }

    fun choose(model: GeminiModel) {
        viewModelScope.launch { repository.choose(model) }
    }
}
