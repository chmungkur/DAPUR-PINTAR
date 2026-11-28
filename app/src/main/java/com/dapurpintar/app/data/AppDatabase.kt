package com.dapurpintar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RecipeEntity::class,
        CookingHistoryEntity::class,
        ShoppingListEntity::class,
        MealPlanEntity::class,
        ShoppingListSourceEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao
    abstract fun cookingHistoryDao(): CookingHistoryDao
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingListSourceDao(): ShoppingListSourceDao

    companion object {

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS cooking_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recipeId TEXT NOT NULL,
                        recipeName TEXT NOT NULL,
                        completedAt INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_cooking_history_completedAt
                    ON cooking_history(completedAt)
                """.trimIndent())
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    ALTER TABLE recipes
                    ADD COLUMN servings INTEGER NOT NULL DEFAULT 2
                """.trimIndent())
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS shopping_list (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ingredient TEXT NOT NULL,
                        quantityText TEXT NOT NULL,
                        normalizedKey TEXT NOT NULL,
                        isPurchased INTEGER NOT NULL DEFAULT 0,
                        sourceRecipeId TEXT,
                        sourceRecipeName TEXT,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_shopping_list_normalizedKey
                    ON shopping_list(normalizedKey)
                """.trimIndent())
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS meal_plans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dayOfWeek INTEGER NOT NULL,
                        mealType TEXT NOT NULL,
                        recipeId TEXT NOT NULL,
                        recipeName TEXT NOT NULL,
                        plannedAt INTEGER NOT NULL,
                        FOREIGN KEY(recipeId) REFERENCES recipes(id)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())

                database.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    index_meal_plans_dayOfWeek_mealType
                    ON meal_plans(dayOfWeek, mealType)
                """.trimIndent())

                database.execSQL("""
                    CREATE INDEX IF NOT EXISTS
                    index_meal_plans_recipeId
                    ON meal_plans(recipeId)
                """.trimIndent())
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    ALTER TABLE shopping_list
                    ADD COLUMN manualQuantityText TEXT NOT NULL DEFAULT ''
                """.trimIndent())

                database.execSQL("""
                    ALTER TABLE shopping_list
                    ADD COLUMN weeklyQuantityText TEXT NOT NULL DEFAULT ''
                """.trimIndent())

                database.execSQL("""
                    ALTER TABLE shopping_list
                    ADD COLUMN hasManualEntry INTEGER NOT NULL DEFAULT 0
                """.trimIndent())

                database.execSQL("""
                    UPDATE shopping_list
                    SET weeklyQuantityText = quantityText
                    WHERE sourceRecipeId = '__weekly_plan__'
                """.trimIndent())

                database.execSQL("""
                    UPDATE shopping_list
                    SET manualQuantityText = quantityText
                    WHERE sourceRecipeId IS NULL
                       OR sourceRecipeId != '__weekly_plan__'
                """.trimIndent())

                database.execSQL("""
                    UPDATE shopping_list
                    SET hasManualEntry = 0
                    WHERE sourceRecipeId = '__weekly_plan__'
                """.trimIndent())

                database.execSQL("""
                    UPDATE shopping_list
                    SET hasManualEntry = 1
                    WHERE sourceRecipeId IS NULL
                       OR sourceRecipeId != '__weekly_plan__'
                """.trimIndent())
            }
        }


        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS shopping_list_sources (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        shoppingListId INTEGER NOT NULL,
                        sourceType TEXT NOT NULL,
                        sourceId TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        quantityText TEXT NOT NULL,
                        FOREIGN KEY(shoppingListId)
                            REFERENCES shopping_list(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                """.trimIndent())

                database.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    index_shopping_list_sources_shoppingListId_sourceType_sourceId
                    ON shopping_list_sources(
                        shoppingListId,
                        sourceType,
                        sourceId
                    )
                """.trimIndent())

                database.execSQL("""
                    CREATE INDEX IF NOT EXISTS
                    index_shopping_list_sources_sourceType_sourceId
                    ON shopping_list_sources(sourceType, sourceId)
                """.trimIndent())

                // Sumber resep lama dipindahkan sebagai RECIPE.
                // manualQuantityText di versi lama merupakan salinan
                // quantityText, bukan kontribusi manual terpisah.
                database.execSQL("""
                    INSERT OR IGNORE INTO shopping_list_sources (
                        shoppingListId,
                        sourceType,
                        sourceId,
                        sourceName,
                        quantityText
                    )
                    SELECT
                        id,
                        'RECIPE',
                        sourceRecipeId,
                        COALESCE(NULLIF(sourceRecipeName, ''), 'Resep'),
                        quantityText
                    FROM shopping_list
                    WHERE sourceRecipeId IS NOT NULL
                      AND sourceRecipeId != '__weekly_plan__'
                      AND COALESCE(quantityText, '') != ''
                """.trimIndent())

                // Data lama dipindahkan tanpa menggandakan kontribusi mingguan.
                database.execSQL("""
                    INSERT OR IGNORE INTO shopping_list_sources (
                        shoppingListId,
                        sourceType,
                        sourceId,
                        sourceName,
                        quantityText
                    )
                    SELECT
                        id,
                        'LEGACY',
                        'legacy:' || id,
                        'Data lama',
                        CASE
                            WHEN COALESCE(manualQuantityText, '') != ''
                                THEN manualQuantityText
                            WHEN COALESCE(weeklyQuantityText, '') = ''
                                THEN quantityText
                            ELSE ''
                        END
                    FROM shopping_list
                    WHERE sourceRecipeId IS NULL
                      AND (
                          COALESCE(manualQuantityText, '') != ''
                          OR (
                              COALESCE(quantityText, '') != ''
                              AND COALESCE(weeklyQuantityText, '') = ''
                          )
                      )
                """.trimIndent())

                // Kontribusi menu mingguan dipindahkan secara terpisah.
                database.execSQL("""
                    INSERT OR IGNORE INTO shopping_list_sources (
                        shoppingListId,
                        sourceType,
                        sourceId,
                        sourceName,
                        quantityText
                    )
                    SELECT
                        id,
                        'WEEKLY',
                        'weekly-plan',
                        'Menu Mingguan',
                        CASE
                            WHEN COALESCE(weeklyQuantityText, '') != ''
                                THEN weeklyQuantityText
                            ELSE quantityText
                        END
                    FROM shopping_list
                    WHERE sourceRecipeId = '__weekly_plan__'
                       OR (
                           COALESCE(weeklyQuantityText, '') != ''
                           AND sourceRecipeId IS NULL
                       )
                """.trimIndent())
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dapur_pintar.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
