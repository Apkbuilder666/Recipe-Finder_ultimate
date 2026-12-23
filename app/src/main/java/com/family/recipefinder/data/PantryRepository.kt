package com.family.recipefinder.data

import com.family.recipefinder.data.local.AddedIngredientEntity
import com.family.recipefinder.data.local.IngredientDao
import com.family.recipefinder.data.local.SelectedIngredientEntity
import com.family.recipefinder.data.local.SettingDao
import com.family.recipefinder.data.local.SettingEntity
import com.family.recipefinder.model.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Remembers the chosen ingredients and preferences between visits. */
class PantryRepository(
    private val ingredients: IngredientDao,
    private val settings: SettingDao,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val selected: Flow<List<String>> = ingredients.observeSelected()

    /** Ingredients beyond the standard chips, ticked or not. */
    val added: Flow<List<String>> =
        ingredients.observeAdded().map { names -> names.filterNot(IngredientCatalogue::isStandard) }

    val preferences: Flow<Preferences> = settings.observe(KEY).map { stored ->
        try {
            stored?.let { json.decodeFromString<Preferences>(it) }
        } catch (_: SerializationException) {
            null
        } ?: Preferences()
    }

    suspend fun select(name: String) {
        val now = System.currentTimeMillis()
        // First, so that closing the app in between can't lose the ingredient.
        if (!IngredientCatalogue.isStandard(name)) ingredients.insertAdded(AddedIngredientEntity(name, now))
        ingredients.select(SelectedIngredientEntity(name, now))
    }

    suspend fun unselect(name: String) = ingredients.unselect(name)

    /** Takes an added ingredient off the Pantry altogether. */
    suspend fun forget(name: String) {
        ingredients.unselect(name)
        ingredients.deleteAdded(name)
    }

    suspend fun setPreferences(preferences: Preferences) =
        settings.put(SettingEntity(KEY, json.encodeToString(preferences)))

    private companion object {
        const val KEY = "preferences"
    }
}
