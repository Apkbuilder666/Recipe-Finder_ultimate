package com.family.recipefinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientCatalogueTest {

    @Test
    fun `typed names settle on the chip's name`() {
        assertEquals("Tomato", IngredientCatalogue.normalise(" tomato "))
        assertEquals("Toor dal", IngredientCatalogue.normalise("TOOR  DAL"))
        assertEquals("Brinjal", IngredientCatalogue.normalise("eggplant"))
        assertEquals("Dragon fruit", IngredientCatalogue.normalise("dragon fruit"))
        assertNull(IngredientCatalogue.normalise("  "))
        assertNull(IngredientCatalogue.normalise("123"))
    }

    @Test
    fun `suggestions put the closest names first and skip selected ones`() {
        assertEquals("Tomato", IngredientCatalogue.suggest("tom", emptySet()).first())
        assertTrue("Tomato" !in IngredientCatalogue.suggest("tom", setOf("Tomato")))
        assertEquals(listOf("Okra"), IngredientCatalogue.suggest("bhin", emptySet()))
        assertTrue("Toor dal" in IngredientCatalogue.suggest("dal", emptySet(), limit = 9))
        assertTrue(IngredientCatalogue.suggest("", emptySet()).isEmpty())
    }

    @Test
    fun `no ingredient is listed twice`() = assertEquals(IngredientCatalogue.all.size, IngredientCatalogue.all.toSet().size)
}
