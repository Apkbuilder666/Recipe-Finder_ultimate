package com.family.recipefinder.ui.pantry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.recipefinder.data.IngredientCatalogue
import com.family.recipefinder.data.PantryRepository
import com.family.recipefinder.model.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChipGroup(val title: String, val names: List<String>)

data class PantryState(
    val loaded: Boolean = false,
    val suggestions: List<String> = emptyList(),
    /** Typed text that can be added as it is, because it is not in the catalogue. */
    val customEntry: String? = null,
    val selected: Set<String> = emptySet(),
    val groups: List<ChipGroup> = emptyList(),
    val expanded: Boolean = false,
    /** Ingredients that can be taken off the Pantry, and whether that is being done now. */
    val added: Set<String> = emptySet(),
    val removing: Boolean = false,
    val preferences: Preferences = Preferences(),
)

class PantryViewModel(private val repository: PantryRepository) : ViewModel() {

    /** Read directly by the text field: going through [state] would lag behind fast typing. */
    var queryText by mutableStateOf("")
        private set
    private val query = MutableStateFlow("")
    private val expanded = MutableStateFlow(false)

    private val removing = MutableStateFlow(false)

    val state: StateFlow<PantryState> =
        combine(
            combine(query, expanded, removing, ::Triple),
            repository.added,
            repository.selected,
            repository.preferences,
        ) { (query, expanded, removing), added, selected, prefs ->
            pantryState(query, expanded, added.toSet(), selected, prefs, removing)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PantryState())

    fun onQueryChange(text: String) {
        // A comma finishes an ingredient, so "rice, dal, onion" can be typed or pasted in one go.
        val parts = text.split(',', '\n')
        parts.dropLast(1).forEach(::add)
        setQuery(parts.last().trimStart())
    }

    fun submitQuery() {
        add(queryText)
        setQuery("")
    }

    fun pick(name: String) {
        add(name)
        setQuery("")
    }

    fun toggle(name: String) {
        viewModelScope.launch {
            if (name in state.value.selected) repository.unselect(name) else repository.select(name)
        }
    }

    fun forget(name: String) {
        viewModelScope.launch { repository.forget(name) }
    }

    fun toggleRemoving() = removing.update { !it }

    fun toggleExpanded() = expanded.update { !it }

    fun setPreferences(preferences: Preferences) {
        viewModelScope.launch { repository.setPreferences(preferences) }
    }

    private fun setQuery(text: String) {
        queryText = text
        query.value = text
    }

    private fun add(typed: String) {
        val name = IngredientCatalogue.normalise(typed) ?: return
        viewModelScope.launch { repository.select(name) }
    }

    companion object {
        internal fun pantryState(
            query: String,
            expanded: Boolean,
            added: Set<String>,
            selected: List<String>,
            preferences: Preferences,
            removing: Boolean = false,
        ): PantryState {
            val chosen = selected.toSet()
            val visible = added + chosen
            val catalogueGroups = IngredientCatalogue.groups.map { group ->
                ChipGroup(group.title, group.common + if (expanded) group.more else group.more.filter { it in visible })
            }
            val own = visible.filter { IngredientCatalogue.groupOf(it) == null }
            val normalised = IngredientCatalogue.normalise(query)
            return PantryState(
                loaded = true,
                suggestions = IngredientCatalogue.suggest(query, exclude = chosen),
                customEntry = normalised?.takeIf { IngredientCatalogue.groupOf(it) == null && it !in chosen },
                selected = chosen,
                groups = (listOf(ChipGroup("Your items", own)) + catalogueGroups).filter { it.names.isNotEmpty() },
                expanded = expanded,
                added = added,
                removing = removing && added.isNotEmpty(),
                preferences = preferences,
            )
        }
    }
}
