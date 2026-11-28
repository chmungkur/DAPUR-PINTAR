package com.dapurpintar.app

import android.app.Activity
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.repository.RecipeRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class RecipeFormActivity : AppCompatActivity() {

    private lateinit var repository: RecipeRepository
    private var editingId: String? = null

    private lateinit var etName: EditText
    private lateinit var etCategory: EditText
    private lateinit var etDescription: EditText
    private lateinit var etPrep: EditText
    private lateinit var etCook: EditText
    private lateinit var spDifficulty: Spinner
    private lateinit var etServings: EditText
    private lateinit var etIngredients: EditText
    private lateinit var etSteps: EditText
    private lateinit var btnSave: MaterialButton

    private val difficulties = listOf("Mudah", "Sedang", "Sulit")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recipe_form)

        repository = RecipeRepository(applicationContext)
        editingId = intent.getStringExtra("recipe_id")

        etName = findViewById(R.id.etRecipeName)
        etCategory = findViewById(R.id.etRecipeCategory)
        etDescription = findViewById(R.id.etRecipeDescription)
        etPrep = findViewById(R.id.etPrepMinutes)
        etCook = findViewById(R.id.etCookMinutes)
        spDifficulty = findViewById(R.id.spRecipeDifficulty)
        etServings = findViewById(R.id.etRecipeServings)
        etIngredients = findViewById(R.id.etRecipeIngredients)
        etSteps = findViewById(R.id.etRecipeSteps)
        btnSave = findViewById(R.id.btnSaveRecipe)

        findViewById<android.view.View>(R.id.btnFormBack).setOnClickListener {
            finish()
        }

        spDifficulty.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            difficulties
        )

        if (editingId != null) {
            title = "Edit Resep"
            btnSave.text = "Simpan Perubahan"
            loadRecipe(editingId!!)
        } else {
            title = "Tambah Resep"
            etPrep.setText("10")
            etCook.setText("20")
            etServings.setText("2")
        }

        btnSave.setOnClickListener {
            saveRecipe()
        }
    }

    private fun loadRecipe(id: String) {
        lifecycleScope.launch {
            try {
                val recipe = withContext(Dispatchers.IO) {
                    repository.getRecipeById(id)
                } ?: throw IllegalArgumentException("Resep tidak ditemukan.")

                etName.setText(recipe.name)
                etCategory.setText(recipe.category)
                etDescription.setText(recipe.description)
                etPrep.setText(recipe.prepMinutes.toString())
                etCook.setText(recipe.cookMinutes.toString())
                etServings.setText(recipe.servings.toString())
                etIngredients.setText(recipe.ingredients)
                etSteps.setText(recipe.steps)

                val difficultyIndex = difficulties.indexOf(recipe.difficulty)
                spDifficulty.setSelection(
                    if (difficultyIndex >= 0) difficultyIndex else 0
                )

            } catch (error: Exception) {
                Toast.makeText(
                    this@RecipeFormActivity,
                    error.message ?: "Gagal memuat resep.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    private fun saveRecipe() {
        val name = etName.text.toString().trim()
        val category = etCategory.text.toString().trim()
        val description = etDescription.text.toString().trim()

        val prep = etPrep.text.toString().trim().toIntOrNull()
        val cook = etCook.text.toString().trim().toIntOrNull()
        val servings = etServings.text.toString().trim().toIntOrNull()

        if (prep == null || cook == null || servings == null) {
            Toast.makeText(
                this,
                "Waktu dan jumlah porsi harus berupa angka yang valid.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val recipe = RecipeEntity(
            id = editingId ?: UUID.randomUUID().toString(),
            name = name,
            category = category,
            description = description,
            prepMinutes = prep,
            cookMinutes = cook,
            difficulty = spDifficulty.selectedItem.toString(),
            ingredients = etIngredients.text.toString().trim(),
            steps = etSteps.text.toString().trim(),
            servings = servings
        )

        btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (editingId == null) {
                        repository.addRecipe(recipe)
                    } else {
                        repository.updateRecipe(recipe)
                    }
                }

                setResult(Activity.RESULT_OK)
                Toast.makeText(
                    this@RecipeFormActivity,
                    "Resep berhasil disimpan.",
                    Toast.LENGTH_SHORT
                ).show()
                finish()

            } catch (error: Exception) {
                btnSave.isEnabled = true
                Toast.makeText(
                    this@RecipeFormActivity,
                    error.message ?: "Gagal menyimpan resep.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
