package com.dapurpintar.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.MealPlanEntity

class MealPlanRepository(context: Context) {

    private val database = AppDatabase.get(context.applicationContext)
    private val mealDao = database.mealPlanDao()
    private val recipeDao = database.recipeDao()
    private val shoppingRepository =
        ShoppingListRepository(context.applicationContext)

    companion object {
        const val BREAKFAST = "Sarapan"
        const val LUNCH = "Makan Siang"
        const val DINNER = "Makan Malam"

        val MEAL_TYPES = listOf(BREAKFAST, LUNCH, DINNER)

        val DAYS = listOf(
            "Senin", "Selasa", "Rabu", "Kamis",
            "Jumat", "Sabtu", "Minggu"
        )
    }

    suspend fun getAll(): List<MealPlanEntity> =
        mealDao.getAll()

    suspend fun getByDay(day: Int): List<MealPlanEntity> {
        require(day in 1..7) { "Hari tidak valid." }
        return mealDao.getByDay(day)
    }

    suspend fun saveMeal(
        day: Int,
        mealType: String,
        recipeId: String
    ) {
        require(day in 1..7) { "Hari tidak valid." }
        require(mealType in MEAL_TYPES) {
            "Waktu makan tidak valid."
        }

        database.withTransaction {
            val recipe = recipeDao.getById(recipeId)
                ?: throw IllegalArgumentException("Resep tidak ditemukan.")

            mealDao.save(
                MealPlanEntity(
                    dayOfWeek = day,
                    mealType = mealType,
                    recipeId = recipe.id,
                    recipeName = recipe.name
                )
            )

            syncWeeklyShoppingList()
        }
    }

    suspend fun removeMeal(day: Int, mealType: String): Int {
        require(day in 1..7) { "Hari tidak valid." }
        require(mealType in MEAL_TYPES) {
            "Waktu makan tidak valid."
        }

        return database.withTransaction {
            val removed = mealDao.deleteSlot(day, mealType)

            if (removed > 0) {
                syncWeeklyShoppingList()
            }

            removed
        }
    }

    suspend fun clearWeek(): Int =
        database.withTransaction {
            val removed = mealDao.clearAll()
            syncWeeklyShoppingList()
            removed
        }

    private suspend fun syncWeeklyShoppingList() {
        val plans = mealDao.getAll()

        val recipes = plans.mapNotNull { plan ->
            recipeDao.getById(plan.recipeId)
        }

        shoppingRepository.replaceFromWeeklyPlan(recipes)
    }

    suspend fun getPlanCount(): Int =
        mealDao.count()
}
