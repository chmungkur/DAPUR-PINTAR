package com.dapurpintar.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.ShoppingListEntity
import com.dapurpintar.app.data.ShoppingListSourceEntity
import java.util.Locale

class ShoppingListRepository(context: Context) {

    private val database = AppDatabase.get(context.applicationContext)
    private val dao = database.shoppingListDao()
    private val sourceDao = database.shoppingListSourceDao()

    companion object {
        private const val MANUAL = "MANUAL"
        private const val RECIPE = "RECIPE"
        private const val WEEKLY = "WEEKLY"
        private const val LEGACY = "LEGACY"

        private const val MANUAL_SOURCE = "manual"
        private const val WEEKLY_SOURCE = "weekly-plan"
    }

    suspend fun getAll(): List<ShoppingListEntity> = dao.getAll()

    suspend fun getPending(): List<ShoppingListEntity> = dao.getPending()

    suspend fun addManual(ingredient: String, quantity: String = "") {
        val name = ingredient.trim()
        require(name.isNotBlank()) {
            "Nama bahan tidak boleh kosong."
        }

        database.withTransaction {
            val item = getOrCreateItem(name)
            val existing = sourceDao.findSource(
                item.id, MANUAL, MANUAL_SOURCE
            )

            upsertSource(
                item = item,
                type = MANUAL,
                sourceId = MANUAL_SOURCE,
                sourceName = "Tambahan manual",
                quantity = mergeQuantity(
                    existing?.quantityText.orEmpty(),
                    quantity.trim()
                )
            )

            recomputeItem(item.id)
        }
    }

    suspend fun addFromRecipe(recipe: RecipeEntity): Int {
        require(recipe.id.isNotBlank()) {
            "ID resep tidak valid."
        }

        val aggregated = aggregateRecipeIngredients(recipe)

        require(aggregated.isNotEmpty()) {
            "Resep ini belum memiliki daftar bahan yang valid."
        }

        return database.withTransaction {
            val affectedIds = sourceDao.getAll()
                .filter {
                    it.sourceType == RECIPE &&
                        it.sourceId == recipe.id
                }
                .map { it.shoppingListId }
                .toMutableSet()

            // Hapus kontribusi lama resep ini terlebih dahulu.
            // Ini mencegah jumlah terduplikasi ketika porsi berubah.
            sourceDao.deleteBySource(RECIPE, recipe.id)

            aggregated.forEach { (key, value) ->
                val item = getOrCreateItem(value.first)
                affectedIds.add(item.id)

                upsertSource(
                    item = item,
                    type = RECIPE,
                    sourceId = recipe.id,
                    sourceName = recipe.name,
                    quantity = value.second
                )
            }

            affectedIds.forEach { recomputeItem(it) }
            aggregated.size
        }
    }

    suspend fun replaceFromWeeklyPlan(
        recipes: List<RecipeEntity>
    ): Int {
        return database.withTransaction {
            val affectedIds = sourceDao.getAll()
                .filter { it.sourceType == WEEKLY }
                .map { it.shoppingListId }
                .toMutableSet()

            // Hanya kontribusi menu mingguan yang diganti.
            sourceDao.deleteBySource(WEEKLY, WEEKLY_SOURCE)

            val aggregated = linkedMapOf<String, Pair<String, String>>()

            recipes.forEach { recipe ->
                parseIngredients(recipe).forEach { line ->
                    val parsed = splitQuantity(line)
                    val name = parsed.second.trim()
                    val key = normalize(name)

                    if (key.isNotBlank()) {
                        val previous = aggregated[key]

                        aggregated[key] = if (previous == null) {
                            name to parsed.first
                        } else {
                            previous.first to mergeQuantity(
                                previous.second,
                                parsed.first
                            )
                        }
                    }
                }
            }

            aggregated.forEach { (_, value) ->
                val item = getOrCreateItem(value.first)
                affectedIds.add(item.id)

                upsertSource(
                    item = item,
                    type = WEEKLY,
                    sourceId = WEEKLY_SOURCE,
                    sourceName = "Menu Mingguan",
                    quantity = value.second
                )
            }

            affectedIds.forEach { recomputeItem(it) }
            aggregated.size
        }
    }

    suspend fun detachRecipeSource(recipeId: String): Int {
        require(recipeId.isNotBlank()) {
            "ID resep tidak boleh kosong."
        }

        return database.withTransaction {
            val affectedIds = sourceDao.getAll()
                .filter {
                    it.sourceType == RECIPE &&
                        it.sourceId == recipeId.trim()
                }
                .map { it.shoppingListId }
                .distinct()

            val deleted = sourceDao.deleteBySource(
                RECIPE,
                recipeId.trim()
            )

            affectedIds.forEach { recomputeItem(it) }
            deleted
        }
    }

    private suspend fun getOrCreateItem(
        ingredient: String
    ): ShoppingListEntity {
        val name = ingredient.trim()
        val key = normalize(name)

        require(key.isNotBlank()) {
            "Nama bahan tidak valid."
        }

        val existing = dao.findByKey(key)
        if (existing != null) return existing

        val id = dao.insert(
            ShoppingListEntity(
                ingredient = name,
                quantityText = "",
                normalizedKey = key,
                manualQuantityText = "",
                weeklyQuantityText = "",
                hasManualEntry = false
            )
        )

        return dao.findByKey(key)
            ?: throw IllegalStateException(
                "Gagal membuat bahan belanja (ID: $id)."
            )
    }

    private suspend fun upsertSource(
        item: ShoppingListEntity,
        type: String,
        sourceId: String,
        sourceName: String,
        quantity: String
    ) {
        val existing = sourceDao.findSource(
            item.id,
            type,
            sourceId
        )

        if (existing != null) {
            sourceDao.update(
                existing.copy(
                    sourceName = sourceName,
                    quantityText = quantity
                )
            )
        } else {
            val inserted = sourceDao.insert(
                ShoppingListSourceEntity(
                    shoppingListId = item.id,
                    sourceType = type,
                    sourceId = sourceId,
                    sourceName = sourceName,
                    quantityText = quantity
                )
            )

            check(inserted != -1L) {
                "Gagal menyimpan sumber bahan."
            }
        }
    }

    private suspend fun recomputeItem(itemId: Long) {
        val item = dao.getById(itemId) ?: return

        val sources = sourceDao.getByShoppingListId(itemId)

        if (sources.isEmpty()) {
            dao.deleteById(itemId)
            return
        }

        val totalQuantity = sources.fold("") { total, source ->
            mergeQuantity(total, source.quantityText)
        }

        val manualQuantity = sources
            .filter {
                it.sourceType == MANUAL ||
                    it.sourceType == LEGACY
            }
            .fold("") { total, source ->
                mergeQuantity(total, source.quantityText)
            }

        val weeklyQuantity = sources
            .filter { it.sourceType == WEEKLY }
            .fold("") { total, source ->
                mergeQuantity(total, source.quantityText)
            }

        val sourceSummary = sources
            .map { source ->
                when (source.sourceType) {
                    RECIPE -> "Resep: ${source.sourceName}"
                    WEEKLY -> "Menu Mingguan"
                    MANUAL -> "Tambahan manual"
                    LEGACY -> "Data lama"
                    else -> source.sourceName
                }
            }
            .distinct()
            .joinToString(" • ")

        dao.update(
            item.copy(
                quantityText = totalQuantity,
                manualQuantityText = manualQuantity,
                weeklyQuantityText = weeklyQuantity,
                hasManualEntry = sources.any {
                    it.sourceType == MANUAL ||
                        it.sourceType == LEGACY
                },
                sourceRecipeId = null,
                sourceRecipeName = sourceSummary
            )
        )
    }

    suspend fun setPurchased(id: Long, purchased: Boolean) {
        require(id > 0) {
            "ID bahan tidak valid."
        }
        dao.setPurchased(id, purchased)
    }

    suspend fun deleteItem(id: Long) {
        require(id > 0) {
            "ID bahan tidak valid."
        }

        check(dao.deleteById(id) == 1) {
            "Bahan tidak ditemukan."
        }
    }

    suspend fun clearPurchased(): Int = dao.deletePurchased()

    suspend fun clearAll(): Int = dao.deleteAll()

    suspend fun getCount(): Int = dao.count()

    suspend fun getPurchasedCount(): Int = dao.countPurchased()

    private fun aggregateRecipeIngredients(
        recipe: RecipeEntity
    ): Map<String, Pair<String, String>> {
        val aggregated = linkedMapOf<String, Pair<String, String>>()

        parseIngredients(recipe).forEach { line ->
            val parsed = splitQuantity(line)
            val name = parsed.second.trim()
            val key = normalize(name)

            if (key.isNotBlank()) {
                val previous = aggregated[key]

                aggregated[key] = if (previous == null) {
                    name to parsed.first
                } else {
                    previous.first to mergeQuantity(
                        previous.second,
                        parsed.first
                    )
                }
            }
        }

        return aggregated
    }

    private fun parseIngredients(recipe: RecipeEntity): List<String> {
        return recipe.ingredients
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map {
                it.removePrefix("• ")
                    .removePrefix("- ")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .toList()
    }

    private fun normalize(value: String): String {
        return value.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
    }

    private fun splitQuantity(line: String): Pair<String, String> {
        val trimmed = line.trim()

        val match = Regex(
            """^(\d+\s+\d+\s*/\s*\d+|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?\s+[½¼¾⅓⅔⅛⅜⅝⅞]|\d+(?:[.,]\d+)?[½¼¾⅓⅔⅛⅜⅝⅞]?|[½¼¾⅓⅔⅛⅜⅝⅞])(?:\s+(.+))?$"""
        ).matchEntire(trimmed) ?: return "" to trimmed

        val amount = match.groupValues[1].trim()
        val remainder = match.groupValues[2].trim()

        if (remainder.isBlank()) return amount to ""

        val units = listOf(
            "sendok makan", "sendok teh", "sendok sayur",
            "kilogram", "miligram", "mililiter", "kiloliter",
            "sendok", "cangkir", "mangkuk", "bungkus",
            "sachet", "paket", "batang", "lembar", "butir",
            "siung", "potong", "ruas", "ikat", "ekor",
            "gram", "liter", "gelas", "piring", "buah",
            "iris", "sdm", "sdt", "sach", "pack",
            "slice", "cup", "pcs", "kg", "mg", "ml",
            "cc", "gr", "ons", "cm", "mm", "g", "l"
        ).distinct().sortedByDescending { it.length }

        val unit = units.firstOrNull {
            remainder.startsWith(it, ignoreCase = true) &&
                (
                    remainder.length == it.length ||
                        remainder[it.length].isWhitespace()
                    )
        }

        return if (unit != null) {
            val ingredient = remainder.substring(unit.length).trim()
            "$amount $unit" to ingredient
        } else {
            amount to remainder
        }
    }

    private fun mergeQuantity(first: String, second: String): String {
        val parts = listOf(first, second)
            .flatMap { it.split(" + ") }
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val groups = linkedMapOf<String, String>()

        parts.forEach { part ->
            val parsed = parseSimpleQuantity(part)

            val key = if (parsed == null) {
                "text:${part.lowercase(Locale.ROOT)}"
            } else {
                val unit = parsed.second

                when {
                    unit.isBlank() -> "unitless"

                    unit in setOf(
                        "kg", "kilogram", "gram", "g", "gr",
                        "ons", "mg", "miligram"
                    ) -> "weight"

                    unit in setOf(
                        "liter", "l", "ml", "mililiter", "cc"
                    ) -> "volume"

                    else -> "unit:$unit"
                }
            }

            val previous = groups[key]

            groups[key] = if (previous == null) {
                part
            } else {
                mergeQuantityPair(previous, part)
            }
        }

        return groups.values.joinToString(" + ")
    }

    private fun mergeQuantityPair(
        first: String,
        second: String
    ): String {
        val aText = first.trim()
        val bText = second.trim()

        if (aText.isBlank()) return bText
        if (bText.isBlank()) return aText
        if (aText.equals(bText, ignoreCase = true)) return aText

        val a = parseSimpleQuantity(aText)
        val b = parseSimpleQuantity(bText)

        if (a != null && b != null) {
            val firstUnit = a.second
            val secondUnit = b.second

            var total: Double? = null

            if (firstUnit == secondUnit) {
                total = a.first + b.first
            } else {
                val firstConversion = unitConversion(firstUnit)
                val secondConversion = unitConversion(secondUnit)

                if (
                    firstConversion != null &&
                    secondConversion != null &&
                    firstConversion.first == secondConversion.first
                ) {
                    val totalInBase =
                        a.first * firstConversion.second +
                            b.first * secondConversion.second

                    total = totalInBase / firstConversion.second
                }
            }

            if (total != null && total.isFinite()) {
                val formatted = String.format(
                    Locale.US,
                    "%.3f",
                    total
                )
                    .trimEnd('0')
                    .trimEnd('.')
                    .replace(".", ",")

                return if (firstUnit.isBlank()) {
                    formatted
                } else {
                    "$formatted $firstUnit"
                }
            }
        }

        return "$aText + $bText"
    }

    private fun unitConversion(
        unit: String
    ): Pair<String, Double>? {
        return when (unit.trim().lowercase(Locale.ROOT)) {
            "kg", "kilogram" -> "weight" to 1000.0
            "gram", "g", "gr" -> "weight" to 1.0
            "ons" -> "weight" to 100.0
            "mg", "miligram" -> "weight" to 0.001
            "liter", "l" -> "volume" to 1000.0
            "ml", "mililiter", "cc" -> "volume" to 1.0
            else -> null
        }
    }

    private fun parseSimpleQuantity(
        value: String
    ): Pair<Double, String>? {
        val trimmed = value.trim()

        val match = Regex(
            """^(\d+(?:[.,]\d+)?(?:\s+\d+\s*/\s*\d+|\s*/\s*\d+|\s+[½¼¾⅓⅔⅛⅜⅝⅞])?|\d+(?:[.,]\d+)?[½¼¾⅓⅔⅛⅜⅝⅞]|[½¼¾⅓⅔⅛⅜⅝⅞])\s*(.*)$"""
        ).matchEntire(trimmed) ?: return null

        val amountText = match.groupValues[1].trim()
        val unit = match.groupValues[2]
            .trim()
            .lowercase(Locale.ROOT)

        val fractions = mapOf(
            '½' to 0.5,
            '¼' to 0.25,
            '¾' to 0.75,
            '⅓' to (1.0 / 3.0),
            '⅔' to (2.0 / 3.0),
            '⅛' to 0.125,
            '⅜' to 0.375,
            '⅝' to 0.625,
            '⅞' to 0.875
        )

        val number = when {
            amountText.contains('/') -> {
                val parts = amountText.split(Regex("\\s+"))

                val whole: Double
                val fractionText: String

                if (parts.size == 2) {
                    whole = parts[0].replace(",", ".")
                        .toDoubleOrNull() ?: return null
                    fractionText = parts[1]
                } else {
                    whole = 0.0
                    fractionText = parts[0]
                }

                val fractionParts = fractionText.split('/')
                if (fractionParts.size != 2) return null

                val numerator = fractionParts[0].trim()
                    .toDoubleOrNull() ?: return null
                val denominator = fractionParts[1].trim()
                    .toDoubleOrNull() ?: return null

                if (denominator == 0.0) return null
                whole + numerator / denominator
            }

            amountText.lastOrNull()?.let {
                fractions.containsKey(it)
            } == true -> {
                val fractionChar = amountText.last()
                val fraction = fractions[fractionChar] ?: return null
                val wholeText = amountText.dropLast(1).trim()

                val whole = if (wholeText.isBlank()) {
                    0.0
                } else {
                    wholeText.replace(",", ".")
                        .toDoubleOrNull() ?: return null
                }

                whole + fraction
            }

            else -> amountText.replace(",", ".")
                .toDoubleOrNull() ?: return null
        }

        if (!number.isFinite() || number <= 0) return null
        return number to unit
    }
}
