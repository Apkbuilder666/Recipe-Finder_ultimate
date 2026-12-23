package com.family.recipefinder.data.gemini

import com.family.recipefinder.model.Difficulty
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.model.RecipeIngredient
import java.security.MessageDigest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/** Reads the model's JSON and keeps only complete, sensible recipes. A broken one never hides the good ones. */
internal object RecipeParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<Recipe> {
        val items = try {
            json.decodeFromString<Answer>(jsonObjectIn(text)).recipes
        } catch (e: SerializationException) {
            throw GeminiException(AppError.BAD_RESPONSE, "The reply was not the expected JSON", e)
        }
        val recipes = items.mapNotNull(::toRecipe).distinctBy { it.id }
        if (recipes.isEmpty()) throw GeminiException(AppError.BAD_RESPONSE, "None of ${items.size} recipes was complete")
        return recipes
    }

    /** Without an enforced schema, some models wrap the JSON in a code fence or add a sentence. */
    private fun jsonObjectIn(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start in 0..<end) text.substring(start, end + 1) else text
    }

    private fun toRecipe(element: JsonElement): Recipe? {
        val raw = try {
            json.decodeFromJsonElement<RawRecipe>(element)
        } catch (_: SerializationException) {
            return null
        }
        val title = raw.title.tidy()
        val ingredients = raw.ingredients
            .map { RecipeIngredient(it.item.tidy(), it.amount.orEmpty().tidy(), it.inPantry) }
            .filter { it.item.isNotEmpty() }
        val steps = raw.steps.map { it.tidy().replace(LEADING_NUMBER, "") }.filter { it.isNotEmpty() }
        val difficulty = Difficulty.entries.find { it.label.equals(raw.difficulty.trim(), ignoreCase = true) }
        val valid = title.isNotEmpty() && ingredients.isNotEmpty() && steps.isNotEmpty() && difficulty != null &&
            raw.minutes in 1..MAX_MINUTES && raw.servings in 1..MAX_SERVINGS
        if (!valid) return null
        return Recipe(
            id = idFor(title, ingredients, steps),
            title = title,
            minutes = raw.minutes,
            difficulty = difficulty,
            isVeg = raw.isVeg,
            servings = raw.servings,
            ingredients = ingredients,
            steps = steps,
            knownAs = raw.knownAs.orEmpty().tidy(),
        )
    }

    /** The same recipe always gets the same id, so saving it twice keeps one copy. */
    private fun idFor(title: String, ingredients: List<RecipeIngredient>, steps: List<String>): String {
        val content = (listOf(title) + ingredients.map { it.label } + steps).joinToString("\n")
        return MessageDigest.getInstance("SHA-256").digest(content.toByteArray())
            .take(12).joinToString("") { "%02x".format(it) }
    }

    private fun String.tidy() = trim().replace(WHITESPACE, " ")

    private val WHITESPACE = Regex("\\s+")
    private val LEADING_NUMBER = Regex("""^(?:step\s*)?\d+\s*[.):]\s+""", RegexOption.IGNORE_CASE)
    private const val MAX_MINUTES = 1440
    private const val MAX_SERVINGS = 50

    @Serializable
    private class Answer(val recipes: List<JsonElement>)

    @Serializable
    private class RawRecipe(
        val title: String,
        val minutes: Int,
        val difficulty: String,
        @SerialName("is_veg") val isVeg: Boolean,
        val servings: Int,
        val ingredients: List<RawIngredient>,
        val steps: List<String>,
        @SerialName("known_as") val knownAs: String? = null,
    )

    @Serializable
    private class RawIngredient(
        val item: String,
        val amount: String? = null,
        @SerialName("in_pantry") val inPantry: Boolean,
    )
}
