package com.family.recipefinder.data.gemini

import com.family.recipefinder.TestData.answer
import com.family.recipefinder.TestData.recipeJson
import com.family.recipefinder.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RecipeParserTest {

    private fun assertBad(text: String) {
        val e = assertThrows(GeminiException::class.java) { RecipeParser.parse(text) }
        assertEquals(AppError.BAD_RESPONSE, e.error)
    }

    @Test
    fun `reads a complete recipe`() {
        val recipe = RecipeParser.parse(
            answer(recipeJson("Curd Rice", 20, "Medium", true, listOf("Rice" to true, "Mustard seeds" to false), listOf("Mix.", "Pour."))),
        ).single()
        assertEquals("Curd Rice", recipe.title)
        assertEquals(20, recipe.minutes)
        assertEquals(Difficulty.MEDIUM, recipe.difficulty)
        assertEquals(listOf("Mustard seeds"), recipe.missing)
        assertEquals("Rice, 1 cup", recipe.ingredients.first().label)
        assertEquals(listOf("Mix.", "Pour."), recipe.steps)
    }

    @Test
    fun `rejects text that is not the expected JSON`() {
        assertBad("")
        assertBad("Sorry, I can't help with that.")
        assertBad("[]")
        assertBad("""{"recipes":null}""")
        assertBad("""{"recipes":[]}""")
        assertBad("""{"dishes":[]}""")
        assertBad(answer(recipeJson("Curd Rice")).dropLast(25)) // cut off half-way
    }

    @Test
    fun `drops broken recipes and keeps good ones`() {
        val recipes = RecipeParser.parse(
            answer(
                recipeJson("Good"),
                """{"title":"No steps or ingredients"}""",
                recipeJson("  "),
                recipeJson("Zero time", minutes = 0),
                recipeJson("Wordy time", minutes = "\"half an hour\""),
                recipeJson("Odd difficulty", difficulty = "Impossible"),
                recipeJson("Empty steps", steps = listOf(" ")),
                recipeJson("No ingredients", ingredients = emptyList()),
                "\"just text\"",
                "null",
            ),
        )
        assertEquals(listOf("Good"), recipes.map { it.title })
    }

    @Test
    fun `fails when no recipe is usable`() = assertBad(answer(recipeJson("Bad", minutes = -5)))

    @Test
    fun `tidies spaces and step numbers but keeps quantities`() {
        val recipe = RecipeParser.parse(
            answer(recipeJson("Tomato   Pappu", steps = listOf("1. Wash the dal.", "Step 2: Cook it.", "3 whistles are enough.", "1.5 cups of water go in."))),
        ).single()
        assertEquals("Tomato Pappu", recipe.title)
        assertEquals(listOf("Wash the dal.", "Cook it.", "3 whistles are enough.", "1.5 cups of water go in."), recipe.steps)
    }

    @Test
    fun `same recipe gets the same id and duplicates collapse`() {
        val one = recipeJson("Upma")
        assertEquals(1, RecipeParser.parse(answer(one, one)).size)
        val other = recipeJson("Upma", steps = listOf("Roast the rava first."))
        assertNotEquals(RecipeParser.parse(answer(one)).single().id, RecipeParser.parse(answer(other)).single().id)
    }
}
