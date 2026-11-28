package com.dapurpintar.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.SeedImporter
import com.dapurpintar.app.data.validation.RecipeValidator
import com.dapurpintar.app.update.RecipeUpdateManager

class RecipeRepository(context: Context) {

    private val appContext = context.applicationContext
    private val database = AppDatabase.get(appContext)
    private val dao = database.recipeDao()
    private val shoppingListRepository = ShoppingListRepository(appContext)

    suspend fun initialize() {
        dao.insertMissing(SeedImporter.readAssets(appContext))
        dao.normalizeSnackCategory()
    }

    private fun validateAndNormalize(recipe: RecipeEntity): RecipeEntity {
        val normalized = recipe.copy(
            id = recipe.id.trim(),
            name = recipe.name.trim(),
            category = recipe.category.trim(),
            description = recipe.description.trim(),
            difficulty = recipe.difficulty.trim(),
            ingredients = recipe.ingredients.trim(),
            steps = recipe.steps.trim()
        )

        val error = RecipeValidator.validate(normalized)
        require(error == null) {
            error ?: "Data resep tidak valid."
        }

        return normalized
    }

    suspend fun getRecipes(query: String = ""): List<RecipeEntity> {
        return if (query.isBlank()) {
            dao.getAll()
        } else {
            dao.search(query.trim())
        }
    }

    suspend fun getFeaturedRecipes(): List<RecipeEntity> =
        dao.getFeaturedRecipes()

    suspend fun getRecipeById(id: String): RecipeEntity? {
        return dao.getById(id.trim())
    }

    suspend fun addRecipe(recipe: RecipeEntity) {
        val validated = validateAndNormalize(recipe)

        require(dao.getById(validated.id) == null) {
            "ID resep sudah digunakan."
        }

        dao.insertRecipe(validated.copy(isFavorite = false))
    }

    suspend fun updateRecipe(recipe: RecipeEntity) {
        val validated = validateAndNormalize(recipe)

        val affectedRows = dao.updateRecipeContent(
            id = validated.id,
            name = validated.name,
            category = validated.category,
            description = validated.description,
            prepMinutes = validated.prepMinutes,
            cookMinutes = validated.cookMinutes,
            difficulty = validated.difficulty,
            ingredients = validated.ingredients,
            steps = validated.steps,
            servings = validated.servings
        )

        check(affectedRows == 1) {
            "Resep tidak ditemukan atau gagal diperbarui."
        }
    }

    suspend fun deleteRecipe(id: String) {
        require(id.isNotBlank()) {
            "ID resep tidak boleh kosong."
        }

        database.withTransaction {
            val affectedRows = dao.deleteById(id.trim())

            check(affectedRows == 1) {
                "Resep tidak ditemukan atau gagal dihapus."
            }

            shoppingListRepository.detachRecipeSource(id.trim())

            val remainingPlans = database.mealPlanDao().getAll()

            val remainingRecipes = remainingPlans.mapNotNull { plan ->
                dao.getById(plan.recipeId)
            }

            shoppingListRepository.replaceFromWeeklyPlan(remainingRecipes)
        }
    }

    suspend fun importRecipes(json: String): Int {
        val recipes = SeedImporter.parseRecipes(json)

        require(recipes.isNotEmpty()) {
            "Paket resep tidak boleh kosong."
        }

        dao.mergeRecipes(recipes)
        return recipes.size
    }

    suspend fun getCategories(): List<String> =
        dao.getCategories()

    suspend fun getRecipesByCategory(category: String): List<RecipeEntity> =
        dao.getByCategory(category)

    suspend fun getFavorites(): List<RecipeEntity> =
        dao.getFavorites()

    suspend fun getRecipeCount(): Int =
        dao.count()

    suspend fun getFavoriteCount(): Int =
        dao.countFavorites()

    suspend fun setFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    suspend fun getRandomRecipe(): RecipeEntity? =
        dao.getAll().randomOrNull()

    suspend fun updateRecipes(): Result<Int> =
        RecipeUpdateManager(appContext).update()
}
