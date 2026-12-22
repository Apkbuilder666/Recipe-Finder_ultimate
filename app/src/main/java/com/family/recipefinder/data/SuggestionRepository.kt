package com.family.recipefinder.data

import com.family.recipefinder.data.gemini.AppError
import com.family.recipefinder.data.gemini.GeminiClient
import com.family.recipefinder.data.gemini.GeminiException
import com.family.recipefinder.data.gemini.PreferenceFilter
import com.family.recipefinder.data.gemini.RecipeParser
import com.family.recipefinder.data.gemini.RecipePrompt
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.model.Recipe

/** @param nextRound pass this back to get dishes with a different slant. */
data class Suggestions(val recipes: List<Recipe>, val nextRound: Int)

class SuggestionRepository(private val client: GeminiClient) {

    /**
     * Asks for 3 to 5 dishes. Dishes that break a preference or are in [alreadyShown] are dropped, and if fewer
     * than three are left it asks once more. [alreadyShown] is compared on the phone and never sent.
     */
    suspend fun suggest(
        model: String,
        ingredients: List<String>,
        preferences: Preferences,
        alreadyShown: Set<String> = emptySet(),
        round: Int = 0,
    ): Suggestions {
        val found = LinkedHashMap<String, Recipe>()
        var nextRound = round
        var firstError: GeminiException? = null
        repeat(MAX_REQUESTS) {
            if (found.size >= MIN_DISHES) return@repeat
            try {
                val text = client.generateJson(
                    model = model,
                    instruction = RecipePrompt.INSTRUCTION,
                    input = RecipePrompt.input(ingredients, preferences, nextRound),
                    schema = RecipePrompt.SCHEMA,
                )
                PreferenceFilter.apply(RecipeParser.parse(text), preferences)
                    .filterNot { titleKey(it.title) in alreadyShown }
                    .forEach { found.putIfAbsent(titleKey(it.title), it) }
            } catch (e: GeminiException) {
                // A failed top-up must not lose the dishes that did arrive. Only a garbled answer is worth asking again.
                if (e.error != AppError.BAD_RESPONSE && found.isEmpty()) throw e
                firstError = firstError ?: e
            }
            nextRound++
        }
        if (found.isEmpty()) throw firstError ?: GeminiException(AppError.NO_MATCH)
        return Suggestions(found.values.take(MAX_DISHES), nextRound)
    }

    companion object {
        private const val MIN_DISHES = 3
        private const val MAX_DISHES = 5
        private const val MAX_REQUESTS = 2

        fun titleKey(title: String) = title.lowercase().filter { it.isLetterOrDigit() }
    }
}
