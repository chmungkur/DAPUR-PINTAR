package com.dapurpintar.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface RecipeDao {

    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<RecipeEntity>

    @Query("""
        SELECT * FROM recipes
        ORDER BY name COLLATE NOCASE
        LIMIT 10
    """)
    suspend fun getFeaturedRecipes(): List<RecipeEntity>


    @Query("""
    SELECT * FROM recipes
    WHERE name LIKE '%' || :query || '%'
       OR description LIKE '%' || :query || '%'
       OR ingredients LIKE '%' || :query || '%'
       OR steps LIKE '%' || :query || '%'
       OR category LIKE '%' || :query || '%'
    ORDER BY name COLLATE NOCASE
    """)
    suspend fun search(query: String): List<RecipeEntity>

    @Query("""
        SELECT * FROM recipes
        WHERE name LIKE '%' || :query || '%'
            OR description LIKE '%' || :query || '%'
            OR ingredients LIKE '%' || :query || '%'
            OR steps LIKE '%' || :query || '%'
            OR category LIKE '%' || :query || '%'
        ORDER BY name COLLATE NOCASE
        LIMIT :limit
    """)
    suspend fun searchForPlanner(
        query: String,
        limit: Int = 30
    ): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecipeEntity?

    @Query("SELECT * FROM recipes WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE")
    suspend fun getFavorites(): List<RecipeEntity>

    @Query("""
        SELECT * FROM recipes
        WHERE category = :category
        ORDER BY name COLLATE NOCASE
    """)
    suspend fun getByCategory(category: String): List<RecipeEntity>

    @Query("SELECT DISTINCT category FROM recipes ORDER BY category COLLATE NOCASE")
    suspend fun getCategories(): List<String>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM recipes WHERE isFavorite = 1")
    suspend fun countFavorites(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(recipes: List<RecipeEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecipe(recipe: RecipeEntity)

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity): Int

    @Query("""
        UPDATE recipes SET
            name = :name,
            category = :category,
            description = :description,
            prepMinutes = :prepMinutes,
            cookMinutes = :cookMinutes,
            difficulty = :difficulty,
            ingredients = :ingredients,
            steps = :steps,
            servings = :servings
        WHERE id = :id
    """)
    suspend fun updateRecipeContent(
        id: String,
        name: String,
        category: String,
        description: String,
        prepMinutes: Int,
        cookMinutes: Int,
        difficulty: String,
        ingredients: String,
        steps: String,
        servings: Int
    ): Int

    @Transaction
    suspend fun mergeRecipes(recipes: List<RecipeEntity>) {
        for (recipe in recipes) {
            insertMissing(listOf(recipe.copy(isFavorite = false)))

            updateRecipeContent(
                id = recipe.id,
                name = recipe.name,
                category = recipe.category,
                description = recipe.description,
                prepMinutes = recipe.prepMinutes,
                cookMinutes = recipe.cookMinutes,
                difficulty = recipe.difficulty,
                ingredients = recipe.ingredients,
                steps = recipe.steps,
                servings = recipe.servings
            )
        }
    }

    @Query("UPDATE recipes SET category = 'Camilan' WHERE category = 'Camilan/Jajanan'")
    suspend fun normalizeSnackCategory(): Int

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("UPDATE recipes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

}
