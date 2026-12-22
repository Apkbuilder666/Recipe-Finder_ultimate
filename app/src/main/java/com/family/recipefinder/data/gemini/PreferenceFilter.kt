package com.family.recipefinder.data.gemini

import com.family.recipefinder.model.Diet
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.model.Recipe

/**
 * A second check on the model's answer. Preferences are in the prompt, but a model can ignore them,
 * so dishes that plainly break one are dropped here. It is word matching: a safety net, not a guarantee.
 */
internal object PreferenceFilter {

    enum class Problem(val label: String) {
        ALLERGY("allergy"), DIET("diet"), TIME("too slow"), EXTRAS("too many extras")
    }

    fun correctVeg(recipe: Recipe): Recipe = if (recipe.isVeg && recipe.mentions(NON_VEG)) recipe.copy(isVeg = false) else recipe

    /** The first preference that the dish breaks, the most serious first, or null when it fits. */
    fun problem(recipe: Recipe, preferences: Preferences): Problem? {
        val dietFits = when (preferences.diet) {
            Diet.VEG -> recipe.isVeg
            Diet.NON_VEG -> !recipe.isVeg
            Diet.ANY -> true
        }
        return when {
            preferences.allergies.any { recipe.contains(it) } -> Problem.ALLERGY
            !dietFits -> Problem.DIET
            recipe.minutes > (preferences.maxMinutes ?: Int.MAX_VALUE) -> Problem.TIME
            recipe.missing.size > preferences.extras.maxMissing -> Problem.EXTRAS
            else -> null
        }
    }

    private fun Recipe.contains(allergy: String): Boolean {
        val key = allergy.trim().lowercase()
        val ignored = if (key == "dairy" || key == "milk") NOT_DAIRY else null
        return mentions(ALLERGENS[key] ?: listOf(key.removeSuffix("s")), ignored)
    }

    private fun Recipe.mentions(words: List<String>, ignored: Regex? = null): Boolean {
        var text = (listOf(title) + ingredients.map { it.item } + steps).joinToString("\n").lowercase()
        if (ignored != null) text = text.replace(ignored, " ")
        return words.any { Regex("\\b${Regex.escape(it)}(s|es)?\\b").containsMatchIn(text) }
    }

    private val NOT_DAIRY = Regex("""\b(coconut|almond|soy|soya|oat) (milk|cream|yogh?urt)\b|\b(peanut|almond) butter\b""")

    private val NON_VEG = listOf(
        "chicken", "mutton", "lamb", "goat", "beef", "pork", "bacon", "ham", "turkey", "duck", "keema", "meat",
        "fish", "tuna", "salmon", "anchovy", "anchovies", "prawn", "shrimp", "crab", "lobster", "squid", "egg",
    )

    private val DAIRY = listOf(
        "milk", "curd", "yogurt", "yoghurt", "buttermilk", "butter", "ghee", "cheese", "paneer", "cream", "khoya", "malai",
    )

    private val ALLERGENS = mapOf(
        "nuts" to listOf(
            "nut", "peanut", "groundnut", "cashew", "almond", "walnut", "pistachio", "hazelnut", "pecan", "kaju", "badam",
        ),
        "peanut" to listOf("peanut", "groundnut"),
        "peanuts" to listOf("peanut", "groundnut"),
        "dairy" to DAIRY,
        "milk" to DAIRY,
        "gluten" to listOf(
            "wheat", "atta", "maida", "all-purpose flour", "rava", "sooji", "suji", "semolina", "bread", "pasta",
            "noodle", "vermicelli", "seviyan", "roti", "chapati", "naan", "barley", "soy sauce", "asafoetida", "hing",
        ),
        "egg" to listOf("egg", "mayonnaise"),
        "eggs" to listOf("egg", "mayonnaise"),
        "fish" to listOf("fish", "tuna", "salmon", "anchovy", "anchovies", "sardine", "mackerel"),
        "soy" to listOf("soy", "soya", "tofu", "edamame"),
        "shellfish" to listOf("prawn", "shrimp", "crab", "lobster", "shellfish", "clam", "mussel", "oyster", "squid"),
        "sesame" to listOf("sesame", "til", "tahini", "gingelly"),
        "mustard" to listOf("mustard", "sarson"),
    )
}
