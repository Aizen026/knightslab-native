package com.example.data.local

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

@Entity(tableName = "pgn_games")
data class SavedPgnEntity(
    @PrimaryKey val id: String,
    val title: String,
    val white: String,
    val black: String,
    val whiteElo: String?,
    val blackElo: String?,
    val result: String,
    val event: String,
    val site: String,
    val date: String,
    val eco: String?,
    val opening: String?,
    val source: String,
    val pgn: String,
    val moveCount: Int,
    val notes: String,
    val starred: Boolean,
    val savedAt: Long,
    val updatedAt: Long,
    val evalHistoryJson: String?
)

@Dao
interface PgnGameDao {
    @Query("SELECT * FROM pgn_games ORDER BY updatedAt DESC")
    fun observeAllGames(): Flow<List<SavedPgnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(game: SavedPgnEntity)

    @Query("DELETE FROM pgn_games WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM pgn_games")
    suspend fun count(): Int
}

@Database(entities = [SavedPgnEntity::class], version = 1, exportSchema = false)
abstract class KnightLabDatabase : RoomDatabase() {
    abstract fun pgnGameDao(): PgnGameDao

    companion object {
        @Volatile
        private var INSTANCE: KnightLabDatabase? = null

        fun getInstance(context: Context): KnightLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KnightLabDatabase::class.java,
                    "knightlab_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
