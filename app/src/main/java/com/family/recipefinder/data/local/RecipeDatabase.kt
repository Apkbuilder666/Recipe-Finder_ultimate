package com.family.recipefinder.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** The recipe itself is stored as JSON: it is always read and written whole. */
@Entity(tableName = "favourite")
data class FavouriteEntity(@PrimaryKey val id: String, val recipeJson: String, val savedAt: Long)

@Entity(tableName = "selected_ingredient")
data class SelectedIngredientEntity(@PrimaryKey val name: String, val addedAt: Long)

/** Every ingredient the cook has added beyond the standard chips. It stays when it is unticked. */
@Entity(tableName = "added_ingredient")
data class AddedIngredientEntity(@PrimaryKey val name: String, val addedAt: Long)

@Entity(tableName = "setting")
data class SettingEntity(@PrimaryKey val key: String, val value: String)

@Dao
interface FavouriteDao {
    @Query("SELECT * FROM favourite ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavouriteEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favourite: FavouriteEntity)

    @Query("DELETE FROM favourite WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface IngredientDao {
    @Query("SELECT name FROM selected_ingredient ORDER BY addedAt, name")
    fun observeSelected(): Flow<List<String>>

    @Query("SELECT name FROM added_ingredient ORDER BY addedAt, name")
    fun observeAdded(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun select(ingredient: SelectedIngredientEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAdded(ingredient: AddedIngredientEntity)

    @Query("DELETE FROM selected_ingredient WHERE name = :name")
    suspend fun unselect(name: String)

    @Query("DELETE FROM added_ingredient WHERE name = :name")
    suspend fun deleteAdded(name: String)
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun put(setting: SettingEntity)
}

@Database(
    entities = [FavouriteEntity::class, SelectedIngredientEntity::class, AddedIngredientEntity::class, SettingEntity::class],
    version = 2,
)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun favourites(): FavouriteDao
    abstract fun ingredients(): IngredientDao
    abstract fun settings(): SettingDao

    companion object {
        /** Version 1 remembered only ticked ingredients. They are carried over, and nothing else is touched. */
        private val FROM_1_TO_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `added_ingredient` (`name` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`name`))")
                db.execSQL("INSERT INTO added_ingredient (name, addedAt) SELECT name, addedAt FROM selected_ingredient")
            }
        }

        /** Never add a destructive fallback here: an update must not cost anyone their favourites. */
        fun open(context: Context, name: String = "recipes.db"): RecipeDatabase =
            Room.databaseBuilder(context, RecipeDatabase::class.java, name).addMigrations(FROM_1_TO_2).build()
    }
}
