package com.dapurpintar.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface ShoppingListDao {

    @Query("""
        SELECT * FROM shopping_list
        ORDER BY isPurchased ASC, ingredient COLLATE NOCASE ASC
    """)
    suspend fun getAll(): List<ShoppingListEntity>

    @Query("""
        SELECT * FROM shopping_list
        WHERE isPurchased = 0
        ORDER BY ingredient COLLATE NOCASE ASC
    """)
    suspend fun getPending(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_list WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ShoppingListEntity?

    @Query("""
        SELECT * FROM shopping_list
        WHERE normalizedKey = :key
        LIMIT 1
    """)
    suspend fun findByKey(key: String): ShoppingListEntity?

    @Insert
    suspend fun insert(item: ShoppingListEntity): Long

    @Update
    suspend fun update(item: ShoppingListEntity)

    @Query("""
        UPDATE shopping_list
        SET isPurchased = :purchased
        WHERE id = :id
    """)
    suspend fun setPurchased(id: Long, purchased: Boolean)

    @Query("""
        UPDATE shopping_list
        SET sourceRecipeId = NULL,
            sourceRecipeName = NULL
        WHERE sourceRecipeId = :recipeId
    """)
    suspend fun clearRecipeSource(recipeId: String): Int

    @Query("DELETE FROM shopping_list WHERE sourceRecipeId = :sourceId")
    suspend fun deleteBySourceRecipeId(sourceId: String): Int

    @Query("DELETE FROM shopping_list WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM shopping_list WHERE isPurchased = 1")
    suspend fun deletePurchased(): Int

    @Query("DELETE FROM shopping_list")
    suspend fun deleteAll(): Int

    @Query("SELECT COUNT(*) FROM shopping_list")
    suspend fun count(): Int

    @Query("""
        SELECT COUNT(*) FROM shopping_list
        WHERE isPurchased = 1
    """)
    suspend fun countPurchased(): Int
}
