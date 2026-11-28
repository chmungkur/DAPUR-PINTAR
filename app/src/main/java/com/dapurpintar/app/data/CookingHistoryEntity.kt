package com.dapurpintar.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cooking_history",
    indices = [Index(value = ["completedAt"])]
)
data class CookingHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recipeId: String,
    val recipeName: String,
    val completedAt: Long
)
