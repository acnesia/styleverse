package com.acnesia.styleverse.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clothing")
data class ClothingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val primaryColor: String = "Inconnue",
    val secondaryColor: String = "",
    val pattern: String = "Uni",
    val material: String = "",
    val fit: String = "",
    val style: String = "Casual",
    val season: String = "Toutes saisons",
    val formality: Int = 2,
    val imagePath: String = "",
    val isFavorite: Boolean = false,
    val isLaundry: Boolean = false,
    val lastWornEpoch: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "looks")
data class LookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val style: String,
    val occasion: String,
    val itemIds: String,
    val score: Int,
    val explanation: String,
    val source: String,
    val rating: Int = 0,
    val wornAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun ids(): List<Long> = itemIds.split(',').mapNotNull { it.toLongOrNull() }
}

@Dao
interface StyleverseDao {
    @Query("SELECT * FROM clothing ORDER BY createdAt DESC")
    fun observeClothing(): Flow<List<ClothingEntity>>

    @Query("SELECT * FROM clothing ORDER BY createdAt DESC")
    suspend fun allClothing(): List<ClothingEntity>

    @Query("SELECT * FROM clothing WHERE id = :id LIMIT 1")
    suspend fun clothingById(id: Long): ClothingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveClothing(item: ClothingEntity): Long

    @Query("DELETE FROM clothing WHERE id = :id")
    suspend fun deleteClothing(id: Long)

    @Query("DELETE FROM clothing")
    suspend fun deleteAllClothing()

    @Query("UPDATE clothing SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE clothing SET isLaundry = :laundry WHERE id = :id")
    suspend fun setLaundry(id: Long, laundry: Boolean)

    @Query("UPDATE clothing SET lastWornEpoch = :time WHERE id IN (:ids)")
    suspend fun markWorn(ids: List<Long>, time: Long)

    @Query("SELECT * FROM looks ORDER BY createdAt DESC")
    fun observeLooks(): Flow<List<LookEntity>>

    @Query("SELECT * FROM looks ORDER BY createdAt DESC")
    suspend fun allLooks(): List<LookEntity>

    @Query("SELECT * FROM looks WHERE id = :id LIMIT 1")
    suspend fun lookById(id: Long): LookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLook(look: LookEntity): Long

    @Query("UPDATE looks SET rating = :rating WHERE id = :id")
    suspend fun rateLook(id: Long, rating: Int)

    @Query("UPDATE looks SET wornAt = :time WHERE id = :id")
    suspend fun markLookWorn(id: Long, time: Long)

    @Query("DELETE FROM looks WHERE id = :id")
    suspend fun deleteLook(id: Long)

    @Query("DELETE FROM looks")
    suspend fun deleteAllLooks()
}

@Database(entities = [ClothingEntity::class, LookEntity::class], version = 1, exportSchema = false)
abstract class StyleverseDatabase : RoomDatabase() {
    abstract fun dao(): StyleverseDao

    companion object {
        @Volatile private var instance: StyleverseDatabase? = null

        fun get(context: Context): StyleverseDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                StyleverseDatabase::class.java,
                "styleverse.db"
            ).build().also { instance = it }
        }
    }
}
