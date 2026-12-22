package com.family.recipefinder

import com.family.recipefinder.model.Difficulty
import com.family.recipefinder.model.Recipe
import com.family.recipefinder.model.RecipeIngredient
import kotlinx.serialization.json.JsonPrimitive

/** The sample content of the design image. */
object TestData {
    val tomatoPappu = Recipe(
        id = "pappu", title = "Tomato Pappu", minutes = 35, difficulty = Difficulty.EASY, isVeg = true, servings = 4,
        ingredients = listOf(
            RecipeIngredient("Toor dal", "1 cup"),
            RecipeIngredient("Tomatoes", "3 chopped"),
            RecipeIngredient("Onion", "1 sliced"),
            RecipeIngredient("Turmeric, salt, oil"),
        ),
        steps = listOf(
            "Wash the dal and pressure cook with turmeric until soft.",
            "Fry the onion in oil, add tomatoes and cook until mushy.",
            "Add the dal and salt, then simmer for 5 minutes.",
        ),
    )
    val curdRice = Recipe(
        id = "curd", title = "Curd Rice", minutes = 20, difficulty = Difficulty.EASY, isVeg = true, servings = 4,
        ingredients = listOf(RecipeIngredient("Rice", "1 cup"), RecipeIngredient("Curd", "2 cups"), RecipeIngredient("Mustard seeds", "1 tsp", false)),
        steps = listOf("Mix the rice and curd.", "Fry the mustard seeds until they pop and pour over."),
    )
    val tomatoRice = Recipe(
        id = "rice", title = "Tomato Rice", minutes = 30, difficulty = Difficulty.MEDIUM, isVeg = true, servings = 4,
        ingredients = listOf(RecipeIngredient("Rice", "1 cup"), RecipeIngredient("Tomatoes", "4"), RecipeIngredient("Green chilli", "2", false)),
        steps = listOf("Cook the rice.", "Fry the tomatoes and chilli, then mix in the rice."),
    )
    val recipes = listOf(tomatoPappu, curdRice, tomatoRice)

    fun recipeJson(
        title: String,
        minutes: Any = 30,
        difficulty: String = "Easy",
        isVeg: Boolean = true,
        ingredients: List<Pair<String, Boolean>> = listOf("Rice" to true),
        steps: List<String> = listOf("Cook it for 10 minutes."),
    ): String {
        val items = ingredients.joinToString { (item, have) -> """{"item":"$item","amount":"1 cup","in_pantry":$have}""" }
        val stepJson = steps.joinToString { JsonPrimitive(it).toString() }
        return """{"title":"$title","minutes":$minutes,"difficulty":"$difficulty","is_veg":$isVeg,"servings":4,"ingredients":[$items],"steps":[$stepJson]}"""
    }

    fun answer(vararg recipes: String) = """{"recipes":[${recipes.joinToString()}]}"""

    /** A full Interactions API response around the model's text. */
    fun interaction(text: String, status: String = "completed") =
        """{"id":"v1_x","object":"interaction","status":"$status","steps":[{"type":"thought","signature":"x"},""" +
            """{"type":"model_output","content":[{"type":"text","text":${JsonPrimitive(text)}}]}]}"""
}
