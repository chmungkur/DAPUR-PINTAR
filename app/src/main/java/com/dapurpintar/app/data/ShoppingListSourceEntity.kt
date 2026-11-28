package com.dapurpintar.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shopping_list_sources",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["shoppingListId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["shoppingListId", "sourceType", "sourceId"],
            unique = true
        ),
        Index(value = ["sourceType", "sourceId"])
    ]
)
data class ShoppingListSourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val shoppingListId: Long,
    val sourceType: String,
    val sourceId: String,
    val sourceName: String,
    val quantityText: String
)
