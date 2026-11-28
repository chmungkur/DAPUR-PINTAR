package com.dapurpintar.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MealPlanDao {

    @Query("""
        SELECT * FROM meal_plans
        ORDER BY dayOfWeek ASC, mealType ASC
    """)
    suspend fun getAll(): List<MealPlanEntity>

    @Query("""
        SELECT * FROM meal_plans
        WHERE dayOfWeek = :day
        ORDER BY mealType ASC
    """)
    suspend fun getByDay(day: Int): List<MealPlanEntity>

    @Query("""
        SELECT * FROM meal_plans
        WHERE dayOfWeek = :day AND mealType = :meal
        LIMIT 1
    """)
    suspend fun getBySlot(day: Int, meal: String): MealPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(plan: MealPlanEntity): Long

    @Query("""
        DELETE FROM meal_plans
        WHERE dayOfWeek = :day AND mealType = :meal
    """)
    suspend fun deleteSlot(day: Int, meal: String): Int

    @Query("DELETE FROM meal_plans")
    suspend fun clearAll(): Int

    @Query("SELECT COUNT(*) FROM meal_plans")
    suspend fun count(): Int
}
