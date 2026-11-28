package com.dapurpintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val difficulty: String,
    val ingredients: String,
    val steps: String,
    val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "2")
    val servings: Int = 2
)
