package com.family.recipefinder.data.gemini

import com.family.recipefinder.model.Diet
import com.family.recipefinder.model.Extras
import com.family.recipefinder.model.Preferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Builds what is sent to Gemini: the ingredients, the preferences and fixed instructions. Nothing else. */
internal object RecipePrompt {

    val STAPLES = listOf("water", "salt", "cooking oil", "turmeric")

    val INSTRUCTION = """
        You suggest home-cooked dishes for a family. Reply only with JSON that matches the schema.
        Suggest 3 to 5 clearly different, real dishes that people actually cook with these ingredients.
        The cook always has ${STAPLES.joinToString(", ")}. Treat these as in the pantry.
        List every ingredient the dish needs. Set in_pantry to false for each one that is not a staple and not in the cook's list.
        Follow every preference strictly. Allergies are a safety rule: never use an allergen or anything made from it.
        is_veg is true only when the dish has no meat, fish, seafood or egg.
        minutes is the total time, including soaking and preparation.
        Write amounts for the number of servings, such as "1 cup" or "3 chopped". Keep item names short.
        Write 3 to 8 short steps in plain English, with heat levels, times and signs of doneness. Do not number them.
        Use the dish's usual name as the title, without adjectives.
        known_as is the most widely known English spelling of the same dish, such as "Lemon rice" for Pulihora. Never a different dish.
    """.trimIndent()

    /** Each "Show different dishes" takes the next hint, so that repeats are rare without sending past results. */
    private val VARIETY = listOf(
        "",
        "Skip the most obvious dishes. Suggest less common ones.",
        "Suggest breakfast, tiffin or snack dishes.",
        "Suggest dry curries, stir-fries and side dishes.",
        "Suggest one-pot meals, soups and stews.",
        "Suggest regional specialities that few people know.",
    )

    fun input(ingredients: List<String>, preferences: Preferences, round: Int): String = buildList {
        add("Ingredients: " + ingredients.joinToString(", "))
        when (preferences.diet) {
            Diet.VEG -> add("Diet: vegetarian only. No meat, fish, seafood or egg.")
            Diet.NON_VEG -> add("Diet: non-vegetarian dishes with meat, fish, seafood or egg.")
            Diet.ANY -> Unit
        }
        if (preferences.cuisine != Preferences.ANY_CUISINE) add("Cuisine: ${preferences.cuisine}")
        preferences.maxMinutes?.let { add("Time: at most $it minutes in total") }
        add("Servings: ${preferences.servings}")
        if (preferences.allergies.isNotEmpty()) add("Allergies: " + preferences.allergies.joinToString(", "))
        add(
            when (preferences.extras) {
                Extras.ONLY_MINE -> "Extra ingredients: none. Use only the ingredients listed and the staples."
                Extras.ALLOW_FEW -> "Extra ingredients: at most ${preferences.extras.maxMissing} per dish that are not listed. Spices count, so leave out optional ones."
            },
        )
        VARIETY[round % VARIETY.size].takeIf { it.isNotEmpty() }?.let { add("Variety: $it") }
    }.joinToString("\n")

    /**
     * Deliberately without minItems, maxItems, minimum and maximum. Google turns the schema into a state machine with a
     * size limit, those bounds multiply its size, and a schema over the limit is refused. RecipeParser checks them instead.
     */
    val SCHEMA: JsonObject = Json.parseToJsonElement(
        """
        {
          "type": "object",
          "properties": {
            "recipes": {
              "type": "array",
              "items": {
                "type": "object",
                "properties": {
                  "title": {"type": "string"},
                  "known_as": {"type": "string"},
                  "minutes": {"type": "integer"},
                  "difficulty": {"type": "string", "enum": ["Easy", "Medium", "Hard"]},
                  "is_veg": {"type": "boolean"},
                  "servings": {"type": "integer"},
                  "ingredients": {
                    "type": "array",
                    "items": {
                      "type": "object",
                      "properties": {
                        "item": {"type": "string"},
                        "amount": {"type": "string"},
                        "in_pantry": {"type": "boolean"}
                      },
                      "required": ["item", "amount", "in_pantry"]
                    }
                  },
                  "steps": {"type": "array", "items": {"type": "string"}}
                },
                "required": ["title", "known_as", "minutes", "difficulty", "is_veg", "servings", "ingredients", "steps"]
              }
            }
          },
          "required": ["recipes"]
        }
        """,
    ).jsonObject
}
