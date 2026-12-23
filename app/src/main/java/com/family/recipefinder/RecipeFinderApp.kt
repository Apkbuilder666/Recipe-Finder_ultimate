package com.family.recipefinder

import android.app.Application
import androidx.room.Room
import com.family.recipefinder.data.ApiKeyRepository
import com.family.recipefinder.data.FavouritesRepository
import com.family.recipefinder.data.ModelRepository
import com.family.recipefinder.data.PantryRepository
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.data.gemini.GeminiClient
import com.family.recipefinder.data.local.RecipeDatabase
import com.family.recipefinder.data.photo.PhotoRepository
import java.io.File

class RecipeFinderApp : Application() {

    private val database by lazy { Room.databaseBuilder(this, RecipeDatabase::class.java, "recipes.db").build() }
    val apiKey by lazy {
        ApiKeyRepository(getSharedPreferences(ApiKeyRepository.PREFS_NAME, MODE_PRIVATE), BuildConfig.GEMINI_API_KEY)
    }
    private val gemini by lazy { GeminiClient(apiKey::current, BuildConfig.GEMINI_BASE_URL) }

    val pantry by lazy { PantryRepository(database.selectedIngredients(), database.settings()) }
    val favourites by lazy { FavouritesRepository(database.favourites()) }
    val models by lazy { ModelRepository(gemini, database.settings()) }
    val photos by lazy { PhotoRepository(File(filesDir, "photos"), File(cacheDir, "photos")) }
    val suggestions by lazy { SuggestionRepository(gemini) }
}
