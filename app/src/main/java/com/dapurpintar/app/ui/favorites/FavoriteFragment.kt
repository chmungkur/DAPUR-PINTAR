package com.dapurpintar.app.ui.favorites

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.MainActivity
import com.dapurpintar.app.R
import com.dapurpintar.app.RecipeAdapter
import com.dapurpintar.app.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FavoriteFragment : Fragment(R.layout.fragment_favorites) {

    private lateinit var adapter: RecipeAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: TextView
    private lateinit var resultCount: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.rvFavorites)
        emptyState = view.findViewById(R.id.tvFavoriteEmpty)
        resultCount = view.findViewById(R.id.tvFavoriteCount)

        adapter = RecipeAdapter { recipe ->
            (requireActivity() as MainActivity).openRecipe(recipe.id)
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
        recyclerView.isNestedScrollingEnabled = false

        loadFavorites()
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) loadFavorites()
    }

    private fun loadFavorites() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val favorites = withContext(Dispatchers.IO) {
                    AppDatabase.get(requireContext())
                        .recipeDao()
                        .getFavorites()
                }

                adapter.submit(favorites)
                resultCount.text = "${favorites.size} resep tersimpan"

                val isEmpty = favorites.isEmpty()
                emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
                recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE

            } catch (error: Exception) {
                resultCount.text = "Gagal memuat Favorit"
                emptyState.visibility = View.VISIBLE
                emptyState.text = "Terjadi kesalahan saat memuat resep Favorit."
            }
        }
    }
}
