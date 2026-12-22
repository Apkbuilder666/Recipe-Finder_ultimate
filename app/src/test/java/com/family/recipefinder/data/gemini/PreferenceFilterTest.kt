package com.family.recipefinder.data.gemini

import com.family.recipefinder.TestData.curdRice
import com.family.recipefinder.TestData.recipes
import com.family.recipefinder.TestData.tomatoPappu
import com.family.recipefinder.TestData.tomatoRice
import com.family.recipefinder.model.Diet
import com.family.recipefinder.model.Extras
import com.family.recipefinder.model.Preferences
import com.family.recipefinder.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PreferenceFilterTest {

    private fun titles(preferences: Preferences, list: List<com.family.recipefinder.model.Recipe> = recipes) =
        fitting(list, preferences).map { it.title }

    private fun fitting(list: List<com.family.recipefinder.model.Recipe>, preferences: Preferences) =
        list.map(PreferenceFilter::correctVeg).filter { PreferenceFilter.problem(it, preferences) == null }

    private fun with(vararg items: String) = tomatoPappu.copy(ingredients = items.map { RecipeIngredient(it) }, steps = listOf("Cook."))

    @Test
    fun `defaults keep everything`() = assertEquals(3, titles(Preferences()).size)

    @Test
    fun `only my items drops dishes with something missing`() =
        assertEquals(listOf("Tomato Pappu"), titles(Preferences(extras = Extras.ONLY_MINE)))

    @Test
    fun `more than two extras is too many`() {
        val greedy = curdRice.copy(ingredients = List(3) { RecipeIngredient("Extra $it", inPantry = false) })
        assertEquals(emptyList<String>(), titles(Preferences(), listOf(greedy)))
    }

    @Test
    fun `time limit is inclusive`() =
        assertEquals(listOf("Curd Rice", "Tomato Rice"), titles(Preferences(maxMinutes = 30)))

    @Test
    fun `a dish wrongly marked veg is caught`() {
        val eggCurry = with("Eggs", "Onion")
        assertEquals(emptyList<String>(), titles(Preferences(diet = Diet.VEG), listOf(eggCurry)))
        assertFalse(PreferenceFilter.correctVeg(eggCurry).isVeg)
        assertEquals(1, titles(Preferences(diet = Diet.VEG), listOf(with("Eggplant"))).size)
    }

    @Test
    fun `non-veg keeps only non-veg`() =
        assertEquals(listOf("Fish"), titles(Preferences(diet = Diet.NON_VEG), listOf(tomatoRice, with("Fish").copy(title = "Fish"))))

    @Test
    fun `allergens are found under other names, without false alarms`() {
        fun safe(allergy: String, vararg items: String) = titles(Preferences(allergies = listOf(allergy)), listOf(with(*items))).isNotEmpty()
        assertFalse(safe("Nuts", "Roasted cashews"))
        assertFalse(safe("Dairy", "Ghee"))
        assertFalse(safe("Gluten", "Rava"))
        assertFalse(safe("Kiwis", "Kiwi"))
        assertFalse(safe("Dairy", "Coconut milk", "Paneer"))
        assertEquals(true, safe("Nuts", "Coconut", "Nutmeg"))
        assertEquals(true, safe("Dairy", "Coconut milk"))
    }

    @Test
    fun `allergens hidden in the steps are found`() {
        val sneaky = with("Rice").copy(steps = listOf("Finish with a spoon of ghee."))
        assertEquals(emptyList<String>(), titles(Preferences(allergies = listOf("Dairy")), listOf(sneaky)))
    }
}
