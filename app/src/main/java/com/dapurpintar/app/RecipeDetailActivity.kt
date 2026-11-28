package com.dapurpintar.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.repository.ShoppingListRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

class RecipeDetailActivity : AppCompatActivity() {

    private var recipeId: String? = null
    private var isFavorite = false
    private var recipe: RecipeEntity? = null
    private var currentServings = 2

    private lateinit var favoriteButton: Button
    private lateinit var servingCount: TextView
    private lateinit var ingredientsView: TextView
    private lateinit var decreaseButton: Button
    private lateinit var increaseButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recipe_detail)

        recipeId = intent.getStringExtra("recipe_id")

        if (recipeId.isNullOrBlank()) {
            finish()
            return
        }

        favoriteButton = findViewById(R.id.btnFavorite)
        servingCount = findViewById(R.id.tvServingCount)
        ingredientsView = findViewById(R.id.tvIngredients)
        decreaseButton = findViewById(R.id.btnDecreaseServings)
        increaseButton = findViewById(R.id.btnIncreaseServings)

        favoriteButton.setOnClickListener {
            toggleFavorite()
        }

        decreaseButton.setOnClickListener {
            if (currentServings > 1) {
                currentServings--
                updatePortionDisplay()
            }
        }

        increaseButton.setOnClickListener {
            if (currentServings < 100) {
                currentServings++
                updatePortionDisplay()
            }
        }

        findViewById<Button>(R.id.btnStartCooking).setOnClickListener {
            val intent = Intent(this, CookingModeActivity::class.java)
            intent.putExtra("recipe_id", recipeId)
            startActivity(intent)
        }

        findViewById<com.google.android.material.button.MaterialButton>(
            R.id.btnAddIngredientsToShopping
        ).setOnClickListener {
            val currentRecipe = recipe
            if (currentRecipe == null) {
                Toast.makeText(this, "Resep belum siap.", Toast.LENGTH_SHORT).show()
            } else {
                lifecycleScope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val adjustedRecipe = currentRecipe.copy(
                                ingredients = ingredientsView.text.toString()
                            )
                            ShoppingListRepository(applicationContext)
                                .addFromRecipe(adjustedRecipe)
                        }
                    }
                    result.onSuccess { count ->
                        Toast.makeText(
                            this@RecipeDetailActivity,
                            "$count bahan resep ditambahkan atau digabungkan.",
                            Toast.LENGTH_LONG
                        ).show()
                    }.onFailure { error ->
                        Toast.makeText(
                            this@RecipeDetailActivity,
                            error.message ?: "Gagal menambahkan bahan.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        loadRecipe()
    }

    private fun loadRecipe() {
        lifecycleScope.launch {
            val loadedRecipe = withContext(Dispatchers.IO) {
                AppDatabase.get(applicationContext)
                    .recipeDao()
                    .getById(recipeId!!)
            }

            if (loadedRecipe == null) {
                Toast.makeText(
                    this@RecipeDetailActivity,
                    "Resep tidak ditemukan.",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            recipe = loadedRecipe
            isFavorite = loadedRecipe.isFavorite
            currentServings = loadedRecipe.servings.coerceIn(1, 100)

            findViewById<TextView>(R.id.tvDetailCategory).text =
                loadedRecipe.category.uppercase()

            findViewById<TextView>(R.id.tvDetailName).text =
                loadedRecipe.name

            findViewById<TextView>(R.id.tvDetailMeta).text =
                "Persiapan ${loadedRecipe.prepMinutes} menit • Memasak ${loadedRecipe.cookMinutes} menit • ${loadedRecipe.difficulty}"

            findViewById<TextView>(R.id.tvDetailDescription).text =
                loadedRecipe.description

            findViewById<TextView>(R.id.tvSteps).text =
                loadedRecipe.steps

            updatePortionDisplay()
            updateFavoriteButton()
        }
    }

    private fun updatePortionDisplay() {
        val loadedRecipe = recipe ?: return
        val baseServings = loadedRecipe.servings.coerceAtLeast(1)
        val multiplier = currentServings.toDouble() / baseServings.toDouble()

        servingCount.text = "$currentServings Porsi"

        ingredientsView.text = loadedRecipe.ingredients
            .lineSequence()
            .joinToString("\n") { line ->
                scaleIngredientLine(line, multiplier)
            }

        decreaseButton.isEnabled = currentServings > 1
        increaseButton.isEnabled = currentServings < 100

        decreaseButton.alpha = if (decreaseButton.isEnabled) 1f else 0.45f
        increaseButton.alpha = if (increaseButton.isEnabled) 1f else 0.45f
    }

    private fun scaleIngredientLine(line: String, multiplier: Double): String {
        if (!multiplier.isFinite() || multiplier <= 0.0) return line

        val trimmed = line.trimStart()
        val bullet = when {
            trimmed.startsWith("• ") -> "• "
            trimmed.startsWith("- ") -> "- "
            else -> ""
        }

        val content = if (bullet.isNotEmpty()) {
            trimmed.removePrefix(bullet)
        } else {
            line
        }

        val match = QUANTITY_REGEX.matchEntire(content) ?: return line

        val first = parseQuantity(match.groupValues[1]) ?: return line
        if (!first.isFinite() || first <= 0.0) return line

        val secondText = match.groupValues[2]
        val description = match.groupValues[3]

        val scaledFirstValue = first * multiplier
        if (!scaledFirstValue.isFinite()) return line

        val scaledFirst = formatQuantity(scaledFirstValue)

        val scaledQuantity = if (secondText.isNotBlank()) {
            val second = parseQuantity(secondText) ?: return line

            if (!second.isFinite() || second < first) return line

            val scaledSecondValue = second * multiplier
            if (!scaledSecondValue.isFinite()) return line

            "$scaledFirst–${formatQuantity(scaledSecondValue)}"
        } else {
            scaledFirst
        }

        return if (description.isBlank()) {
            "$bullet$scaledQuantity"
        } else {
            "$bullet$scaledQuantity $description"
        }
    }

    private fun parseQuantity(value: String): Double? {
        val input = value.trim()
        if (input.isEmpty()) return null

        val fractions = mapOf(
            '¼' to 0.25,
            '½' to 0.5,
            '¾' to 0.75,
            '⅓' to (1.0 / 3.0),
            '⅔' to (2.0 / 3.0),
            '⅛' to 0.125,
            '⅜' to 0.375,
            '⅝' to 0.625,
            '⅞' to 0.875
        )

        val last = input.last()

        if (last in fractions) {
            val wholeText = input.dropLast(1).trim()

            val whole = if (wholeText.isEmpty()) {
                0.0
            } else {
                wholeText.replace(",", ".").toDoubleOrNull() ?: return null
            }

            if (!whole.isFinite() || whole < 0.0) return null
            return whole + fractions.getValue(last)
        }

        if (input.contains("/")) {
            val parts = input.split("/")
            if (parts.size != 2) return null

            val left = parts[0].trim()
            val denominator = parts[1].trim()
                .replace(",", ".").toDoubleOrNull() ?: return null

            if (!denominator.isFinite() || denominator <= 0.0) return null

            val result = if (left.contains(" ")) {
                val mixed = left.split(Regex("\\s+"))
                if (mixed.size != 2) return null

                val whole = mixed[0].replace(",", ".")
                    .toDoubleOrNull() ?: return null
                val numerator = mixed[1].replace(",", ".")
                    .toDoubleOrNull() ?: return null

                if (!whole.isFinite() || !numerator.isFinite()) return null
                if (whole < 0.0 || numerator < 0.0) return null

                whole + numerator / denominator
            } else {
                val numerator = left.replace(",", ".")
                    .toDoubleOrNull() ?: return null

                if (!numerator.isFinite() || numerator < 0.0) return null
                numerator / denominator
            }

            return result.takeIf { it.isFinite() && it > 0.0 }
        }

        val result = input.replace(",", ".").toDoubleOrNull()
            ?: return null

        return result.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun formatQuantity(value: Double): String {
        if (!value.isFinite()) return value.toString()

        val whole = floor(value).toInt()
        val fraction = value - whole

        val commonFractions = listOf(
            0.125 to "⅛",
            0.25 to "¼",
            (1.0 / 3.0) to "⅓",
            0.375 to "⅜",
            0.5 to "½",
            0.625 to "⅝",
            (2.0 / 3.0) to "⅔",
            0.75 to "¾",
            0.875 to "⅞"
        )

        val nearest = commonFractions.minByOrNull {
            abs(fraction - it.first)
        }

        if (nearest != null && abs(fraction - nearest.first) < 0.004) {
            return if (whole == 0) {
                nearest.second
            } else {
                "$whole${nearest.second}"
            }
        }

        if (abs(fraction) < 0.004) {
            return whole.toString()
        }

        return String.format(Locale.US, "%.2f", value)
            .trimEnd('0')
            .trimEnd('.')
            .replace(".", ",")
    }

    private fun toggleFavorite() {
        val id = recipeId ?: return
        val newValue = !isFavorite

        favoriteButton.isEnabled = false

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    AppDatabase.get(applicationContext)
                        .recipeDao()
                        .setFavorite(id, newValue)
                }

                isFavorite = newValue
                updateFavoriteButton()

                Toast.makeText(
                    this@RecipeDetailActivity,
                    if (isFavorite) "Resep disimpan ke Favorit."
                    else "Resep dihapus dari Favorit.",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (_: Exception) {
                Toast.makeText(
                    this@RecipeDetailActivity,
                    "Gagal memperbarui Favorit.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                favoriteButton.isEnabled = true
            }
        }
    }

    private fun updateFavoriteButton() {
        favoriteButton.text = if (isFavorite) "♥" else "♡"
        favoriteButton.contentDescription = if (isFavorite) {
            "Hapus dari Favorit"
        } else {
            "Simpan ke Favorit"
        }
    }

    companion object {
        private val QUANTITY_REGEX = Regex(
            """^((?:\d+\s+\d+\s*/\s*\d+|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?[½¼¾⅓⅔⅛⅜⅝⅞]?|[½¼¾⅓⅔⅛⅜⅝⅞]))(?:\s*[-–—]\s*((?:\d+\s+\d+\s*/\s*\d+|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?[½¼¾⅓⅔⅛⅜⅝⅞]?|[½¼¾⅓⅔⅛⅜⅝⅞])))?\s*(.*)$"""
        )
    }
}
