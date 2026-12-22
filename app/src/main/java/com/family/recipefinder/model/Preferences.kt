package com.family.recipefinder.model

import kotlinx.serialization.Serializable

@Serializable
data class Preferences(
    val diet: Diet = Diet.ANY,
    val cuisine: String = DEFAULT_CUISINE,
    val maxMinutes: Int? = null,
    val servings: Int = 4,
    val allergies: List<String> = emptyList(),
    val extras: Extras = Extras.ALLOW_FEW,
) {
    /** Short line shown on the Pantry, e.g. "Veg · Indian · Up to 30 min · Serves 4". */
    val summary: String
        get() = listOfNotNull(
            diet.label.takeIf { diet != Diet.ANY },
            if (cuisine == ANY_CUISINE) "Any cuisine" else cuisine,
            maxMinutes?.let { "Up to $it min" },
            "Serves $servings",
            allergies.takeIf { it.isNotEmpty() }?.let { "No " + it.joinToString(", ") { a -> a.lowercase() } },
            "Only my items".takeIf { extras == Extras.ONLY_MINE },
        ).joinToString(" · ")

    companion object {
        const val DEFAULT_CUISINE = "Indian"
        const val ANY_CUISINE = "Any"
        val CUISINES = listOf(
            "Indian", "South Indian", "North Indian", "Andhra", "Indo-Chinese",
            "Italian", "Mexican", "Thai", ANY_CUISINE,
        )
        val TIMES = listOf(null, 15, 30, 45, 60)
        val SERVINGS = 1..12
        val COMMON_ALLERGIES = listOf("Nuts", "Dairy", "Gluten", "Egg", "Soy", "Shellfish", "Sesame", "Mustard")
    }
}

@Serializable
enum class Diet(val label: String) { ANY("Any"), VEG("Veg"), NON_VEG("Non-veg") }

@Serializable
enum class Extras(val label: String, val maxMissing: Int) {
    ONLY_MINE("Only my items", 0),
    ALLOW_FEW("Allow 1-2 extra", 2),
}
