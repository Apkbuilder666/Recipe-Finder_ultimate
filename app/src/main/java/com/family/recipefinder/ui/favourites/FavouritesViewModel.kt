package com.family.recipefinder.ui.favourites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.family.recipefinder.data.FavouritesRepository
import com.family.recipefinder.data.photo.PhotoRepository
import com.family.recipefinder.model.Recipe
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavouritesViewModel(
    private val repository: FavouritesRepository,
    private val photos: PhotoRepository,
) : ViewModel() {

    /** Null until the first read from the database. */
    val favourites: StateFlow<List<Recipe>?> =
        repository.favourites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSaved(recipe: Recipe, saved: Boolean) {
        viewModelScope.launch {
            if (saved) {
                repository.save(recipe)
                photos.find(recipe, keep = true)
            } else {
                repository.remove(recipe.id)
                photos.forget(recipe)
            }
        }
    }
}
