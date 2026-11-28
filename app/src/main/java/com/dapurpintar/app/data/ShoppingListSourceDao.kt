package com.dapurpintar.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ShoppingListSourceDao {

    @Query("""
        SELECT * FROM shopping_list_sources
        WHERE shoppingListId = :shoppingListId
        ORDER BY sourceType ASC, sourceName COLLATE NOCASE ASC
    """)
    suspend fun getByShoppingListId(
        shoppingListId: Long
    ): List<ShoppingListSourceEntity>

    @Query("""
        SELECT * FROM shopping_list_sources
        WHERE shoppingListId = :shoppingListId
          AND sourceType = :sourceType
          AND sourceId = :sourceId
        LIMIT 1
    """)
    suspend fun findSource(
        shoppingListId: Long,
        sourceType: String,
        sourceId: String
    ): ShoppingListSourceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(
        source: ShoppingListSourceEntity
    ): Long

    @Update
    suspend fun update(source: ShoppingListSourceEntity)

    @Query("""
        DELETE FROM shopping_list_sources
        WHERE shoppingListId = :shoppingListId
          AND sourceType = :sourceType
          AND sourceId = :sourceId
    """)
    suspend fun deleteSource(
        shoppingListId: Long,
        sourceType: String,
        sourceId: String
    ): Int

    @Query("""
        DELETE FROM shopping_list_sources
        WHERE sourceType = :sourceType
          AND sourceId = :sourceId
    """)
    suspend fun deleteBySource(
        sourceType: String,
        sourceId: String
    ): Int

    @Query("""
        DELETE FROM shopping_list_sources
        WHERE shoppingListId = :shoppingListId
    """)
    suspend fun deleteForShoppingItem(
        shoppingListId: Long
    ): Int

    @Query("SELECT * FROM shopping_list_sources")
    suspend fun getAll(): List<ShoppingListSourceEntity>
}
