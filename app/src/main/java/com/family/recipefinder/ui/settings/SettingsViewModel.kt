package com.family.recipefinder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.recipefinder.data.ApiKeyRepository
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiException
import com.family.recipefinder.data.gemini.GeminiModel
import kotlinx.coroutines.Job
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
    /** The end of the key typed on this phone, so it can be recognised without showing it. Null when there is none. */
    val ownKeyEnding: String? = null,
    val hasBuiltInKey: Boolean = false,
) {
    /** The list loaded, and the chosen model is not in it. */
    val chosenIsGone: Boolean get() = models.isNotEmpty() && models.none { it.id == chosen.id }
}

class SettingsViewModel(private val repository: ModelRepository, private val keys: ApiKeyRepository) : ViewModel() {

    private data class Load(val models: List<GeminiModel> = emptyList(), val loading: Boolean = true, val error: AppError? = null)

    private val load = MutableStateFlow(Load())

    val state: StateFlow<SettingsState> = combine(repository.chosen, load, keys.own) { chosen, load, key ->
        SettingsState(chosen, load.models, load.loading, load.error, key.takeLast(4).ifEmpty { null }, keys.hasBuiltIn)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        job?.cancel()
        load.value = Load()
        job = viewModelScope.launch {
            load.value = try {
                // The default first, then in the order that Google lists them.
                Load(repository.available().sortedByDescending { it.id == ModelRepository.DEFAULT.id }, loading = false)
            } catch (e: GeminiException) {
                Load(loading = false, error = e.error)
            }
        }
    }

    /** Loading the models straight away also shows whether the key works. */
    fun saveKey(typed: String): Boolean = keys.save(typed).also { if (it) refresh() }

    fun removeKey() {
        keys.remove()
        refresh()
    }

    fun choose(model: GeminiModel) {
        viewModelScope.launch { repository.choose(model) }
    }
}
