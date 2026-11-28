package com.dapurpintar.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.data.repository.RecipeRepository
import kotlinx.coroutines.launch

class SearchResultsActivity : AppCompatActivity() {

    private lateinit var repository: RecipeRepository
    private lateinit var adapter: RecipeAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_results)

        repository = RecipeRepository(this)

        findViewById<View>(R.id.btnBackSearchResults).setOnClickListener {
            finish()
        }

        adapter = RecipeAdapter { recipe ->
            startActivity(
                android.content.Intent(this, RecipeDetailActivity::class.java)
                    .putExtra("recipe_id", recipe.id)
            )
        }

        findViewById<RecyclerView>(R.id.rvFullSearchResults).apply {
            layoutManager = LinearLayoutManager(this@SearchResultsActivity)
            adapter = this@SearchResultsActivity.adapter
        }

        loadResults()
    }

    private fun loadResults() {
        lifecycleScope.launch {
            try {
                repository.initialize()

                val query = intent.getStringExtra("search_query").orEmpty()
                val category = intent.getStringExtra("search_category") ?: "Semua Kategori"
                val difficulty = intent.getStringExtra("search_difficulty") ?: "Semua Tingkat"
                val time = intent.getStringExtra("search_time") ?: "Semua Waktu"

                var results = repository.getRecipes(query)

                if (category != "Semua Kategori") {
                    results = results.filter {
                        it.category.equals(category, ignoreCase = true)
                    }
                }

                if (difficulty != "Semua Tingkat") {
                    results = results.filter {
                        it.difficulty.equals(difficulty, ignoreCase = true)
                    }
                }

                results = when (time) {
                    "Maksimal 30 Menit" ->
                        results.filter { it.prepMinutes + it.cookMinutes <= 30 }
                    "Maksimal 60 Menit" ->
                        results.filter { it.prepMinutes + it.cookMinutes <= 60 }
                    "Lebih dari 60 Menit" ->
                        results.filter { it.prepMinutes + it.cookMinutes > 60 }
                    else -> results
                }

                adapter.submit(results)

                findViewById<TextView>(R.id.tvFullSearchCount).text =
                    "${results.size} resep ditemukan"

                findViewById<TextView>(R.id.tvFullSearchStatus).apply {
                    visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
                    text = "Resep tidak ditemukan. Coba ubah kata kunci atau filter."
                }

            } catch (error: Exception) {
                Toast.makeText(
                    this@SearchResultsActivity,
                    error.message ?: "Gagal memuat hasil pencarian.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
