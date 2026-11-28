package com.dapurpintar.app

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.data.repository.RecipeRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RecipeManagementActivity : AppCompatActivity() {

    private lateinit var repository: RecipeRepository
    private lateinit var adapter: ManageRecipeAdapter
    private lateinit var tvCount: TextView
    private lateinit var etSearch: EditText

    private val formLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) {
                loadRecipes()
                Toast.makeText(this, "Data resep berhasil disimpan.", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recipe_management)

        repository = RecipeRepository(applicationContext)

        tvCount = findViewById(R.id.tvManageCount)
        etSearch = findViewById(R.id.etManageSearch)

        adapter = ManageRecipeAdapter(
            onOpen = { recipe ->
                startActivity(
                    Intent(this, RecipeDetailActivity::class.java)
                        .putExtra("recipe_id", recipe.id)
                )
            },
            onEdit = { recipe ->
                formLauncher.launch(
                    Intent(this, RecipeFormActivity::class.java)
                        .putExtra("recipe_id", recipe.id)
                )
            },
            onDelete = { recipe ->
                MaterialAlertDialogBuilder(this)
                    .setTitle("Hapus Resep?")
                    .setMessage(
                        "Resep \"${recipe.name}\" akan dihapus dari perangkat. " +
                        "Tindakan ini tidak dapat dibatalkan."
                    )
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ ->
                        deleteRecipe(recipe.id)
                    }
                    .show()
            }
        )

        findViewById<RecyclerView>(R.id.rvManageRecipes).apply {
            layoutManager = LinearLayoutManager(this@RecipeManagementActivity)
            adapter = this@RecipeManagementActivity.adapter
            setHasFixedSize(true)
        }

        findViewById<MaterialButton>(R.id.btnAddRecipe).setOnClickListener {
            formLauncher.launch(Intent(this, RecipeFormActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnOnlineUpdate).setOnClickListener {
            updateOnline()
        }

        findViewById<MaterialButton>(R.id.btnManageBack).setOnClickListener {
            finish()
        }

        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                loadRecipes(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        loadRecipes()
    }

    private fun loadRecipes(query: String = etSearch.text.toString()) {
        lifecycleScope.launch {
            try {
                val recipes = withContext(Dispatchers.IO) {
                    repository.getRecipes(query)
                }
                adapter.submitList(recipes)
                tvCount.text = "${recipes.size} resep ditemukan"
            } catch (error: Exception) {
                Toast.makeText(
                    this@RecipeManagementActivity,
                    "Gagal memuat resep: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun deleteRecipe(id: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.deleteRecipe(id)
                }
                loadRecipes()
                Toast.makeText(
                    this@RecipeManagementActivity,
                    "Resep berhasil dihapus.",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (error: Exception) {
                Toast.makeText(
                    this@RecipeManagementActivity,
                    error.message ?: "Gagal menghapus resep.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }


    private fun updateOnline() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Perbarui Resep Online?")
            .setMessage(
                "Aplikasi akan memeriksa sumber pembaruan resep yang telah dikonfigurasi."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Perbarui") { _, _ ->
                lifecycleScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        repository.updateRecipes()
                    }

                    result.onSuccess { count ->
                        loadRecipes()
                        MaterialAlertDialogBuilder(this@RecipeManagementActivity)
                            .setTitle("Pembaruan Selesai")
                            .setMessage("$count resep berhasil diperbarui.")
                            .setPositiveButton("Mengerti", null)
                            .show()
                    }.onFailure { error ->
                        MaterialAlertDialogBuilder(this@RecipeManagementActivity)
                            .setTitle("Pembaruan Belum Tersedia")
                            .setMessage(
                                error.message ?: "Sumber pembaruan belum dapat diakses."
                            )
                            .setPositiveButton("Mengerti", null)
                            .show()
                    }
                }
            }
            .show()
    }
}
