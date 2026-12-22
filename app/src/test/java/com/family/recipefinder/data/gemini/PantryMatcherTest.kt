package com.family.recipefinder.data.gemini

import com.family.recipefinder.TestData.tomatoPappu
import com.family.recipefinder.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Test

class PantryMatcherTest {

    private fun missing(item: String, vararg pantry: String) = PantryMatcher
        .markOwned(tomatoPappu.copy(ingredients = listOf(RecipeIngredient(item, inPantry = false))), pantry.toList())
        .missing.isNotEmpty()

    @Test
    fun `other forms of the same name are found`() {
        listOf(
            "Tomatoes" to "Tomato", "Ripe tomatoes, chopped" to "Tomato", "Potatoes" to "Potato", "Eggplant" to "Brinjal",
            "Yogurt" to "Curd", "Basmati rice" to "Rice", "Spinach leaves" to "Spinach", "Egg" to "Eggs", "toor dal" to "Toor dal",
        ).forEach { (item, have) -> assertEquals(item, false, missing(item, have)) }
    }

    @Test
    fun `staples are never missing`() =
        listOf("Water", "Salt", "Salt to taste", "Vegetable oil", "Turmeric powder").forEach { assertEquals(it, false, missing(it)) }

    @Test
    fun `different foods with a shared word stay missing`() {
        listOf("Rice flour" to "Rice", "Coconut milk" to "Coconut", "Tomato ketchup" to "Tomato", "Rice and lentils" to "Rice", "Sesame oil" to "Rice")
            .forEach { (item, have) -> assertEquals(item, true, missing(item, have)) }
    }
}
