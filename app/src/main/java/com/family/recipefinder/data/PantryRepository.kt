package com.family.recipefinder.data

import com.family.recipefinder.data.local.SelectedIngredientDao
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
    private val ingredients: SelectedIngredientDao,
    private val settings: SettingDao,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val selected: Flow<List<String>> = ingredients.observeNames()

    val preferences: Flow<Preferences> = settings.observe(KEY).map { stored ->
        try {
            stored?.let { json.decodeFromString<Preferences>(it) }
        } catch (_: SerializationException) {
            null
        } ?: Preferences()
    }

    suspend fun add(name: String) = ingredients.insert(SelectedIngredientEntity(name, System.currentTimeMillis()))

    suspend fun remove(name: String) = ingredients.delete(name)

    suspend fun setPreferences(preferences: Preferences) =
        settings.put(SettingEntity(KEY, json.encodeToString(preferences)))

    private companion object {
        const val KEY = "preferences"
    }
}
