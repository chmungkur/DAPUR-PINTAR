package com.dapurpintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shopping_list",
    indices = [
        Index(value = ["normalizedKey"])
    ]
)
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val ingredient: String,
    val quantityText: String,
    val normalizedKey: String,

    @ColumnInfo(defaultValue = "''")
    val manualQuantityText: String = "",

    @ColumnInfo(defaultValue = "''")
    val weeklyQuantityText: String = "",

    val hasManualEntry: Boolean = false,

    val isPurchased: Boolean = false,

    val sourceRecipeId: String? = null,
    val sourceRecipeName: String? = null,

    val createdAt: Long = System.currentTimeMillis()
)
