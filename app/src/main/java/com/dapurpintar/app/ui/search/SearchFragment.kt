package com.dapurpintar.app.ui.search

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.MainActivity
import com.dapurpintar.app.R
import com.dapurpintar.app.RecipeAdapter
import com.dapurpintar.app.data.repository.RecipeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchFragment : Fragment(R.layout.fragment_search) {

    private lateinit var repository: RecipeRepository
    private lateinit var adapter: RecipeAdapter
    private lateinit var searchInput: EditText
    private lateinit var categoryChipGroup: ChipGroup
    private var selectedCategory = "Semua Kategori"
    private lateinit var difficultyChipGroup: ChipGroup
    private lateinit var timeChipGroup: ChipGroup
    private var selectedDifficulty = "Semua Tingkat"
    private var selectedTime = "Semua Waktu"
    private lateinit var status: TextView
    private lateinit var resultCount: TextView

    private lateinit var searchPrefs: android.content.SharedPreferences

    private var searchJob: Job? = null
    private var ready = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = RecipeRepository(requireContext())

        searchPrefs = requireContext().getSharedPreferences(
            "dapur_pintar_search_state",
            Context.MODE_PRIVATE
        )

        searchInput = view.findViewById(R.id.etSearchRecipe)
        categoryChipGroup = view.findViewById(R.id.chipGroupCategory)
        difficultyChipGroup = view.findViewById(R.id.chipGroupDifficulty)
        timeChipGroup = view.findViewById(R.id.chipGroupTime)
        status = view.findViewById(R.id.tvSearchStatus)
        resultCount = view.findViewById(R.id.tvSearchCount)

        view.findViewById<View>(R.id.btnShowSearchResults).setOnClickListener {
            val intent = android.content.Intent(
                requireContext(),
                com.dapurpintar.app.SearchResultsActivity::class.java
            ).apply {
                putExtra("search_query", searchInput.text?.toString().orEmpty())
                putExtra("search_category", selectedCategory)
                putExtra("search_difficulty", selectedDifficulty)
                putExtra("search_time", selectedTime)
            }
            startActivity(intent)
        }

        adapter = RecipeAdapter { recipe ->
            (requireActivity() as MainActivity).openRecipe(recipe.id)
        }

        view.findViewById<RecyclerView>(R.id.rvSearchResults).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SearchFragment.adapter
            isNestedScrollingEnabled = true
        }

        setupFilters()
        loadInitialData()
    }

    private fun setupFilters() {
        searchInput.doAfterTextChanged {
            if (ready) {
                saveSearchState()
                scheduleSearch()
            }
        }
    }

    private fun createCategoryChips(categories: List<String>) {
        createFilterChips(
            categoryChipGroup,
            categories,
            "category",
            "Semua Kategori"
        )
    }

    private fun createFilterChips(
        group: ChipGroup,
        options: List<String>,
        key: String,
        defaultValue: String
    ) {
        group.removeAllViews()

        val saved = searchPrefs.getString(key, null)
        val selected = options.firstOrNull { it == saved } ?: defaultValue

        when (key) {
            "category" -> selectedCategory = selected
            "difficulty" -> selectedDifficulty = selected
            "time" -> selectedTime = selected
        }

        var selectedId = View.NO_ID
        val density = resources.displayMetrics.density

        options.forEach { option ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = option
                isCheckable = true
                isClickable = true
                isCheckedIconVisible = false
                chipCornerRadius = 18f * density
                chipStrokeWidth = 1f * density
                textSize = 12f

                setChipStyle(this, option == selected)

                setOnCheckedChangeListener { button, checked ->
                    val changedChip = button as Chip
                    setChipStyle(changedChip, checked)

                    if (checked) {
                        when (key) {
                            "category" -> selectedCategory = button.text.toString()
                            "difficulty" -> selectedDifficulty = button.text.toString()
                            "time" -> selectedTime = button.text.toString()
                        }

                        if (ready) {
                            saveSearchState()
                            scheduleSearch()
                        }
                    }
                }
            }

            if (option == selected) selectedId = chip.id
            group.addView(chip)
        }

        if (selectedId != View.NO_ID) {
            group.check(selectedId)
        }
    }

    private fun setChipStyle(chip: Chip, selected: Boolean) {
        chip.chipBackgroundColor = ColorStateList.valueOf(
            if (selected) Color.parseColor("#F47B35")
            else Color.parseColor("#FFF9F2")
        )
        chip.setTextColor(
            if (selected) Color.WHITE
            else Color.parseColor("#30343B")
        )
        chip.chipStrokeColor = ColorStateList.valueOf(
            if (selected) Color.parseColor("#F47B35")
            else Color.parseColor("#E9DED2")
        )
    }

    private fun saveSearchState() {
        if (!::searchPrefs.isInitialized) return

        searchPrefs.edit()
            .putString("query", searchInput.text?.toString().orEmpty())
            .putString("category", selectedCategory)
            .putString("difficulty", selectedDifficulty)
            .putString("time", selectedTime)
            .apply()
    }

    private fun loadInitialData() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.initialize()

                val categories = listOf("Semua Kategori") +
                    repository.getCategories()

                createCategoryChips(categories)

            createFilterChips(
                difficultyChipGroup,
                listOf("Semua Tingkat", "Mudah", "Sedang", "Sulit"),
                "difficulty",
                "Semua Tingkat"
            )

            createFilterChips(
                timeChipGroup,
                listOf(
                    "Semua Waktu",
                    "Maksimal 30 Menit",
                    "Maksimal 60 Menit",
                    "Lebih dari 60 Menit"
                ),
                "time",
                "Semua Waktu"
            )

                searchInput.setText(
                    searchPrefs.getString("query", "")
                )

    ready = true
                runSearch()

            } catch (error: Exception) {
                status.text = error.message ?: "Gagal memuat data resep."
                resultCount.text = "0 resep"
            }
        }
    }

    private fun scheduleSearch() {
        searchJob?.cancel()

        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(250)
            runSearch()
        }
    }

    private suspend fun runSearch() {
        try {
            status.text = "Mencari resep..."

            val query = searchInput.text?.toString().orEmpty()

            val category = selectedCategory

            val difficulty = selectedDifficulty

            val time = selectedTime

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
                    results.filter {
                        it.prepMinutes + it.cookMinutes <= 30
                    }

                "Maksimal 60 Menit" ->
                    results.filter {
                        it.prepMinutes + it.cookMinutes <= 60
                    }

                "Lebih dari 60 Menit" ->
                    results.filter {
                        it.prepMinutes + it.cookMinutes > 60
                    }

                else -> results
            }

            adapter.submit(results)

            resultCount.text = "${results.size} resep"

            status.text = if (results.isEmpty()) {
                "Resep tidak ditemukan. Coba kata kunci atau filter lain."
            } else {
                "${results.size} resep ditemukan • Tersedia offline"
            }

        } catch (error: Exception) {
            status.text = error.message ?: "Pencarian gagal."
            resultCount.text = "0 resep"
        }
    }
}
