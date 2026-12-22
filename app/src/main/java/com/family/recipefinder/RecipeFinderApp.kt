package com.family.recipefinder

import android.app.Application
import androidx.room.Room
import com.family.recipefinder.data.FavouritesRepository
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.PantryRepository
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.data.gemini.GeminiClient
import com.family.recipefinder.data.local.RecipeDatabase

class RecipeFinderApp : Application() {

    private val database by lazy { Room.databaseBuilder(this, RecipeDatabase::class.java, "recipes.db").build() }
    private val gemini by lazy { GeminiClient(BuildConfig.GEMINI_API_KEY, BuildConfig.GEMINI_BASE_URL) }

    val pantry by lazy { PantryRepository(database.selectedIngredients(), database.settings()) }
    val favourites by lazy { FavouritesRepository(database.favourites()) }
    val models by lazy { ModelRepository(gemini, database.settings()) }
    val suggestions by lazy { SuggestionRepository(gemini) }
}
