package com.family.recipefinder.data

import com.family.recipefinder.data.local.FavouriteDao
import com.family.recipefinder.data.local.FavouriteEntity
import com.family.recipefinder.model.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class FavouritesRepository(private val dao: FavouriteDao) {

    private val json = Json { ignoreUnknownKeys = true }

    val favourites: Flow<List<Recipe>> = dao.observeAll().map { rows ->
        rows.mapNotNull { row ->
            try {
                json.decodeFromString<Recipe>(row.recipeJson)
            } catch (_: SerializationException) {
                null
            }
        }
    }

    suspend fun save(recipe: Recipe) =
        dao.insert(FavouriteEntity(recipe.id, json.encodeToString(recipe), System.currentTimeMillis()))

    suspend fun remove(id: String) = dao.delete(id)
}
