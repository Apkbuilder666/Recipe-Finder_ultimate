package com.family.recipefinder.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The recipe itself is stored as JSON: it is always read and written whole. */
@Entity(tableName = "favourite")
data class FavouriteEntity(@PrimaryKey val id: String, val recipeJson: String, val savedAt: Long)

@Entity(tableName = "selected_ingredient")
data class SelectedIngredientEntity(@PrimaryKey val name: String, val addedAt: Long)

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
interface SelectedIngredientDao {
    @Query("SELECT name FROM selected_ingredient ORDER BY addedAt, name")
    fun observeNames(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(ingredient: SelectedIngredientEntity)

    @Query("DELETE FROM selected_ingredient WHERE name = :name")
    suspend fun delete(name: String)
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun put(setting: SettingEntity)
}

@Database(
    entities = [FavouriteEntity::class, SelectedIngredientEntity::class, SettingEntity::class],
    version = 1,
)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun favourites(): FavouriteDao
    abstract fun selectedIngredients(): SelectedIngredientDao
    abstract fun settings(): SettingDao
}
