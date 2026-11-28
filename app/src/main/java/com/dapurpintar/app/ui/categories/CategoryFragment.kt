package com.dapurpintar.app.ui.categories

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.MainActivity
import com.dapurpintar.app.R
import com.dapurpintar.app.RecipeAdapter
import com.dapurpintar.app.data.repository.RecipeRepository
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch

class CategoryFragment : Fragment(R.layout.fragment_categories) {

    private lateinit var repository: RecipeRepository
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var recipeAdapter: RecipeAdapter

    private lateinit var categoryCount: TextView
    private lateinit var selectedTitle: TextView
    private lateinit var status: TextView

    private var selectedCategory: String? = null

    private data class CategoryItem(
        val name: String,
        val count: Int
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = RecipeRepository(requireContext())

        categoryCount = view.findViewById(R.id.tvCategoryCount)
        selectedTitle = view.findViewById(R.id.tvSelectedCategory)
        status = view.findViewById(R.id.tvCategoryStatus)

        categoryAdapter = CategoryAdapter { category ->
            selectCategory(category)
        }

        recipeAdapter = RecipeAdapter { recipe ->
            (requireActivity() as MainActivity).openRecipe(recipe.id)
        }

        view.findViewById<RecyclerView>(R.id.rvCategories).apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = categoryAdapter
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
        }

        view.findViewById<RecyclerView>(R.id.rvCategoryRecipes).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recipeAdapter
            isNestedScrollingEnabled = false
        }

        loadCategories()
    }

    private fun loadCategories() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val categories = repository.getCategories()

                if (categories.isEmpty()) {
                    categoryCount.text = "0 KATEGORI"
                    categoryAdapter.submit(emptyList())
                    selectedCategory = null
                    selectedTitle.text = "Belum ada kategori"
                    status.text = "Tambahkan resep untuk mulai menjelajahi kategori."
                    recipeAdapter.submit(emptyList())
                    return@launch
                }

                val items = categories.map { category ->
                    CategoryItem(
                        name = category,
                        count = repository.getRecipesByCategory(category).size
                    )
                }

                categoryCount.text = "${items.size} KATEGORI"
                categoryAdapter.submit(items)

                if (selectedCategory !in categories) {
                    selectedCategory = categories.first()
                }

                categoryAdapter.setSelected(selectedCategory)
                loadRecipes(selectedCategory!!)

            } catch (error: Exception) {
                status.text = error.message ?: "Gagal memuat kategori."
            }
        }
    }

    private fun selectCategory(category: String) {
        if (selectedCategory == category) return

        selectedCategory = category
        categoryAdapter.setSelected(category)
        loadRecipes(category)
    }

    private fun loadRecipes(category: String) {
        selectedTitle.text = category
        status.text = "Memuat resep..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val recipes = repository.getRecipesByCategory(category)
                recipeAdapter.submit(recipes)

                status.text = if (recipes.isEmpty()) {
                    "Belum ada resep dalam kategori ini."
                } else {
                    "${recipes.size} resep siap dimasak • Tersedia offline"
                }

            } catch (error: Exception) {
                status.text = error.message ?: "Gagal memuat resep."
            }
        }
    }

    private inner class CategoryAdapter(
        private val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

        private val items = mutableListOf<CategoryItem>()
        private var selected: String? = null

        private val backgrounds = intArrayOf(
            0xFFFFE5D3.toInt(),
            0xFFDFF1E3.toInt(),
            0xFFFFEFCB.toInt(),
            0xFFEAE2FA.toInt(),
            0xFFFFDFE1.toInt(),
            0xFFDDECF8.toInt()
        )

        private val accents = intArrayOf(
            0xFFF47B35.toInt(),
            0xFF39966B.toInt(),
            0xFFD99A28.toInt(),
            0xFF8063B5.toInt(),
            0xFFD75B62.toInt(),
            0xFF4388B8.toInt()
        )

        fun submit(data: List<CategoryItem>) {
            items.clear()
            items.addAll(data)
            notifyDataSetChanged()
        }

        fun setSelected(category: String?) {
            selected = category
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ): CategoryViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_category, parent, false)
            return CategoryViewHolder(view)
        }

        override fun onBindViewHolder(
            holder: CategoryViewHolder,
            position: Int
        ) {
            holder.bind(items[position], position)
        }

        override fun getItemCount(): Int = items.size

        inner class CategoryViewHolder(itemView: View) :
            RecyclerView.ViewHolder(itemView) {

            private val card =
                itemView.findViewById<MaterialCardView>(R.id.categoryCard)

            private val icon =
                itemView.findViewById<TextView>(R.id.tvCategoryIcon)

            private val name =
                itemView.findViewById<TextView>(R.id.tvCategoryName)

            private val count =
                itemView.findViewById<TextView>(R.id.tvCategoryRecipes)

            fun bind(item: CategoryItem, position: Int) {
                val colorIndex = position % backgrounds.size
                val isSelected = item.name == selected

                name.text = item.name
                count.text = "${item.count} resep"
                icon.text = categoryIcon(item.name)

                card.setCardBackgroundColor(
                    if (isSelected) accents[colorIndex]
                    else backgrounds[colorIndex]
                )

                card.strokeWidth = dp(if (isSelected) 2 else 1)
                card.setStrokeColor(
                    ColorStateList.valueOf(
                        if (isSelected) accents[colorIndex]
                        else 0x00FFFFFF
                    )
                )

                name.setTextColor(
                    if (isSelected) 0xFFFFFFFF.toInt()
                    else 0xFF30251F.toInt()
                )

                count.setTextColor(
                    if (isSelected) 0xFFFFF1E8.toInt()
                    else 0xFF82766C.toInt()
                )

                icon.setBackgroundColor(
                    if (isSelected) 0x35FFFFFF
                    else 0x70FFFFFF
                )

                card.contentDescription =
                    "${item.name}, ${item.count} resep"

                card.setOnClickListener {
                    onClick(item.name)
                }
            }
        }
    }

    private fun categoryIcon(category: String): String {
        val value = category.lowercase()

        return when {
            "utama" in value -> "🍛"
            "lauk" in value -> "🍗"
            "sayur" in value -> "🥗"
            "sambal" in value -> "🌶️"
            "camilan" in value || "snack" in value -> "🍟"
            "kue" in value -> "🧁"
            "minum" in value -> "🥤"
            "nusantara" in value -> "🇮🇩"
            "internasional" in value -> "🌎"
            "ikan" in value -> "🐟"
            "ayam" in value -> "🍗"
            "daging" in value -> "🥩"
            "sarapan" in value -> "🍳"
            "sup" in value -> "🍲"
            else -> "🍽️"
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
