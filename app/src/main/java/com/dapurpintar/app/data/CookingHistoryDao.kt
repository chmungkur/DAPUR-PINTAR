package com.dapurpintar.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface CookingHistoryDao {

    @Insert
    suspend fun insert(history: CookingHistoryEntity)

    @Query("""
        SELECT * FROM cooking_history
        ORDER BY completedAt DESC
    """)
    suspend fun getAll(): List<CookingHistoryEntity>

    @Query("SELECT COUNT(*) FROM cooking_history")
    suspend fun count(): Int

    @Query("DELETE FROM cooking_history")
    suspend fun deleteAll()

    @Query("DELETE FROM cooking_history WHERE id = :historyId")
    suspend fun deleteById(historyId: Long)
}
