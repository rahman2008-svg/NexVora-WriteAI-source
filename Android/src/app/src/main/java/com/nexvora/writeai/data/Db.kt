package com.nexvora.writeai.data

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

/** A generated (and possibly edited) piece of writing saved by the user. */
@Entity(tableName = "writing_history")
data class WritingHistory(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val toolId: String,
  val toolTitle: String,
  val optionLabel: String,
  val input: String,
  val output: String,
  val language: String,
  val tone: String,
  val createdAt: Long = System.currentTimeMillis(),
)

/** A favorite keeps its own copy so it survives clearing the history. */
@Entity(tableName = "favorite_writing")
data class FavoriteWriting(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val toolId: String,
  val toolTitle: String,
  val optionLabel: String,
  val input: String,
  val output: String,
  val language: String,
  val tone: String,
  val createdAt: Long = System.currentTimeMillis(),
)

/** Simple persistent key/value settings. */
@Entity(tableName = "writing_preferences")
data class WritingPreferences(@PrimaryKey val key: String, val value: String)

@Dao
interface HistoryDao {
  @Insert suspend fun insert(item: WritingHistory): Long

  @Query("SELECT * FROM writing_history ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<WritingHistory>>

  @Query(
    "SELECT * FROM writing_history WHERE output LIKE '%' || :q || '%' OR input LIKE '%' || :q || '%' " +
      "OR toolTitle LIKE '%' || :q || '%' ORDER BY createdAt DESC"
  )
  fun search(q: String): Flow<List<WritingHistory>>

  @Query("UPDATE writing_history SET output = :output WHERE id = :id")
  suspend fun updateOutput(id: Long, output: String)

  @Query("DELETE FROM writing_history WHERE id = :id") suspend fun delete(id: Long)

  @Query("DELETE FROM writing_history") suspend fun clear()

  @Query("SELECT COUNT(*) FROM writing_history") fun count(): Flow<Int>

  @Query(
    "SELECT COALESCE(SUM(LENGTH(output) - LENGTH(REPLACE(output, ' ', '')) + 1), 0) " +
      "FROM writing_history WHERE LENGTH(output) > 0"
  )
  fun wordCount(): Flow<Int>
}

@Dao
interface FavoriteDao {
  @Insert suspend fun insert(item: FavoriteWriting): Long

  @Query("SELECT * FROM favorite_writing ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<FavoriteWriting>>

  @Query(
    "SELECT * FROM favorite_writing WHERE output LIKE '%' || :q || '%' " +
      "OR toolTitle LIKE '%' || :q || '%' ORDER BY createdAt DESC"
  )
  fun search(q: String): Flow<List<FavoriteWriting>>

  @Query("UPDATE favorite_writing SET output = :output WHERE id = :id")
  suspend fun updateOutput(id: Long, output: String)

  @Query("DELETE FROM favorite_writing WHERE id = :id") suspend fun delete(id: Long)

  @Query("DELETE FROM favorite_writing WHERE toolId = :toolId AND output = :output")
  suspend fun deleteByContent(toolId: String, output: String)

  @Query("SELECT COUNT(*) FROM favorite_writing WHERE toolId = :toolId AND output = :output")
  suspend fun countByContent(toolId: String, output: String): Int

  @Query("SELECT COUNT(*) FROM favorite_writing") fun count(): Flow<Int>
}

@Dao
interface PrefDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(p: WritingPreferences)

  @Query("SELECT * FROM writing_preferences") fun observeAll(): Flow<List<WritingPreferences>>
}

@Database(
  entities = [WritingHistory::class, FavoriteWriting::class, WritingPreferences::class],
  version = 1,
  exportSchema = false,
)
abstract class WriteAiDatabase : RoomDatabase() {
  abstract fun history(): HistoryDao

  abstract fun favorites(): FavoriteDao

  abstract fun prefs(): PrefDao

  companion object {
    @Volatile private var instance: WriteAiDatabase? = null

    fun get(context: Context): WriteAiDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                WriteAiDatabase::class.java,
                "nexvora_writeai.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
