package com.family.recipefinder.model

import kotlinx.serialization.Serializable

@Serializable
data class Recipe(
    val id: String,
    val title: String,
    val minutes: Int,
    val difficulty: Difficulty,
    val isVeg: Boolean,
    val servings: Int,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    /** The name most people know the dish by, for finding a photo. Empty in recipes saved before 1.3. */
    val knownAs: String = "",
) {
    val missing: List<String> get() = ingredients.filterNot { it.inPantry }.map { it.item }
}

@Serializable
data class RecipeIngredient(
    val item: String,
    val amount: String = "",
    val inPantry: Boolean = true,
) {
    val label: String get() = if (amount.isBlank()) item else "$item, $amount"
}

@Serializable
enum class Difficulty(val label: String) { EASY("Easy"), MEDIUM("Medium"), HARD("Hard") }
