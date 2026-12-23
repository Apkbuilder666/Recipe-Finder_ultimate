package com.family.recipefinder.data

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.family.recipefinder.TestData
import com.family.recipefinder.data.local.RecipeDatabase
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Opens a database made by versions 1.0 to 1.3 of the app, as an update does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], application = Application::class)
class UpdateTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `an update keeps ingredients, favourites and settings`() = runBlocking {
        val schema = Json.parseToJsonElement(File("schemas/com.family.recipefinder.data.local.RecipeDatabase/1.json").readText())
            .jsonObject.getValue("database").jsonObject
        val file = app.getDatabasePath("recipes.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { table ->
                val name = table.getValue("tableName").jsonPrimitive.content
                old.execSQL(table.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", name))
            }
            schema.getValue("setupQueries").jsonArray.forEach { old.execSQL(it.jsonPrimitive.content) }
            old.version = 1
            old.execSQL("INSERT INTO selected_ingredient VALUES ('Dragon fruit', 1), ('Tomato', 2)")
            old.execSQL("INSERT INTO favourite VALUES (?, ?, 1)", arrayOf(TestData.curdRice.id, Json.encodeToString(TestData.curdRice)))
            old.execSQL("INSERT INTO setting VALUES ('preferences', '{\"servings\":2}')")
        }

        val db = RecipeDatabase.open(app)
        val pantry = PantryRepository(db.ingredients(), db.settings())
        assertEquals(listOf("Dragon fruit", "Tomato"), pantry.selected.first())
        pantry.unselect("Dragon fruit")
        assertEquals(listOf("Dragon fruit"), pantry.added.first())
        assertEquals(2, pantry.preferences.first().servings)
        assertEquals(listOf(TestData.curdRice), FavouritesRepository(db.favourites()).favourites.first())
        db.close()
    }
}
