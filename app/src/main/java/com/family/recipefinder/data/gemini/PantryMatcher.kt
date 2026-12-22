package com.family.recipefinder.data.gemini

import com.family.recipefinder.data.IngredientCatalogue
import com.family.recipefinder.model.Recipe

/**
 * Corrects ingredients that the model calls missing although the cook has them. Smaller models often do this with
 * another form of the name ("Tomatoes, ripe") or with the staples, and a dish would then be dropped for nothing.
 */
internal object PantryMatcher {

    fun markOwned(recipe: Recipe, pantry: List<String>): Recipe {
        val owned = pantry.map(::words).toSet() + STAPLES
        return recipe.copy(ingredients = recipe.ingredients.map { it.copy(inPantry = it.inPantry || has(it.item, owned)) })
    }

    /** One line can hold several items, such as "Turmeric, salt and oil": all of them must be there. */
    private fun has(item: String, owned: Set<Set<String>>): Boolean {
        val parts = item.replace(IN_BRACKETS, " ").split(SEPARATORS).map(::words).filter { it.isNotEmpty() }
        return parts.isNotEmpty() && parts.all { it in owned }
    }

    /** The words that matter, so "fresh spinach leaves" is spinach, but "rice flour" is not rice. */
    private fun words(name: String): Set<String> {
        val plain = name.lowercase().split(NOT_LETTERS).filter { it.isNotEmpty() && it !in DESCRIPTIONS }.joinToString(" ")
        val known = IngredientCatalogue.normalise(plain) ?: plain
        return known.lowercase().split(' ').filter { it.isNotEmpty() && it !in DESCRIPTIONS }.map(::singular).toSet()
    }

    private fun singular(word: String) = when {
        word.endsWith("oes") -> word.dropLast(2)
        word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }

    private val IN_BRACKETS = Regex("""\([^)]*\)""")
    private val SEPARATORS = Regex(""",|&|/|\band\b""")
    private val NOT_LETTERS = Regex("""[^\p{L}]+""")

    private val DESCRIPTIONS = setOf(
        "fresh", "freshly", "ripe", "large", "medium", "small", "chopped", "finely", "roughly", "sliced", "diced", "minced",
        "grated", "crushed", "peeled", "cubed", "boiled", "cooked", "uncooked", "washed", "soaked", "whole", "plain", "thick",
        "leaves", "basmati", "sona", "masoori", "leftover", "to", "taste", "as", "needed", "of", "for", "a", "pinch",
    )

    private val STAPLES = listOf(
        "water", "hot water", "warm water", "salt", "oil", "cooking oil", "vegetable oil", "sunflower oil", "turmeric", "turmeric powder",
    ).map(::words)
}
