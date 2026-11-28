package com.dapurpintar.app

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.MealPlanEntity
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.repository.MealPlanRepository
import com.dapurpintar.app.data.repository.ShoppingListRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun android.content.Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()

class MealPlannerActivity : AppCompatActivity() {

    private lateinit var mealRepository: MealPlanRepository
    private lateinit var shoppingRepository: ShoppingListRepository
    private val database by lazy { AppDatabase.get(applicationContext) }

    private lateinit var daySpinner: Spinner
    private var selectedDay = 1
    private var currentPlans: List<MealPlanEntity> = emptyList()

    private data class SlotViews(
        val meal: String,
        val recipe: TextView,
        val choose: MaterialButton,
        val remove: MaterialButton
    )

    private lateinit var slots: List<SlotViews>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meal_planner)

        mealRepository = MealPlanRepository(applicationContext)
        shoppingRepository = ShoppingListRepository(applicationContext)

        daySpinner = findViewById(R.id.spinnerPlannerDay)

        val dayAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            MealPlanRepository.DAYS
        )
        dayAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        daySpinner.adapter = dayAdapter

        slots = listOf(
            SlotViews(
                MealPlanRepository.BREAKFAST,
                findViewById(R.id.tvBreakfastRecipe),
                findViewById(R.id.btnBreakfast),
                findViewById(R.id.btnRemoveBreakfast)
            ),
            SlotViews(
                MealPlanRepository.LUNCH,
                findViewById(R.id.tvLunchRecipe),
                findViewById(R.id.btnLunch),
                findViewById(R.id.btnRemoveLunch)
            ),
            SlotViews(
                MealPlanRepository.DINNER,
                findViewById(R.id.tvDinnerRecipe),
                findViewById(R.id.btnDinner),
                findViewById(R.id.btnRemoveDinner)
            )
        )

        slots.forEach { slot ->
            slot.choose.setOnClickListener {
                chooseRecipe(slot.meal)
            }
            slot.remove.setOnClickListener {
                removeRecipe(slot.meal)
            }
        }

        daySpinner.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedDay = position + 1
                    loadDay()
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) = Unit
            }

        findViewById<MaterialButton>(R.id.btnBackPlanner)
            .setOnClickListener { finish() }

        findViewById<MaterialButton>(R.id.btnAddWeekToShopping)
            .setOnClickListener { addWeekToShopping() }
    }

    private fun loadDay() {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    mealRepository.getByDay(selectedDay)
                }
            }

            result.onSuccess { plans ->
                currentPlans = plans
                slots.forEach { slot ->
                    val plan = plans.firstOrNull {
                        it.mealType == slot.meal
                    }
                    slot.recipe.text = plan?.recipeName
                        ?: "Belum ada resep dipilih"
                    slot.remove.visibility =
                        if (plan == null) View.GONE else View.VISIBLE
                    slot.choose.text =
                        if (plan == null) "Pilih Resep" else "Ganti Resep"
                }
            }.onFailure {
                showMessage("Gagal memuat rencana menu.")
            }
        }
    }

    private fun chooseRecipe(meal: String) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 12, 24, 8)
        }

        val searchInput = EditText(this).apply {
            hint = "Cari nama resep, bahan, atau kategori..."
            setSingleLine(true)
            textSize = 14f
            setTextColor(android.graphics.Color.rgb(48, 52, 59))
            setHintTextColor(android.graphics.Color.rgb(145, 145, 145))
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            minHeight = dp(54)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), android.graphics.Color.rgb(233, 222, 210))
            }
            elevation = dp(1).toFloat()
        }

        val recipeList = ListView(this).apply {
            dividerHeight = 1
            isTextFilterEnabled = false
        }

        container.addView(
            searchInput,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        container.addView(
            recipeList,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val adapter = object : ArrayAdapter<RecipeEntity>(
            this,
            android.R.layout.simple_list_item_1,
            mutableListOf()
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: android.view.ViewGroup
            ): View {
                val recipe = getItem(position)
                    ?: return convertView ?: View(this@MealPlannerActivity)

                val row: LinearLayout
                val holder: Pair<TextView, TextView>

                if (convertView is LinearLayout && convertView.tag is Pair<*, *>) {
                    row = convertView
                    @Suppress("UNCHECKED_CAST")
                    holder = row.tag as Pair<TextView, TextView>
                } else {
                    row = LinearLayout(this@MealPlannerActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        val padding = dp(16)
                        setPadding(padding, padding, padding, padding)
                        minimumHeight = dp(76)
                        setBackgroundResource(
                            android.R.drawable.list_selector_background
                        )
                    }

                    val title = TextView(this@MealPlannerActivity).apply {
                        textSize = 15f
                        setTextColor(android.graphics.Color.rgb(48, 52, 59))
                        typeface = androidx.core.content.res.ResourcesCompat.getFont(
                            this@MealPlannerActivity,
                            R.font.inter_bold
                        )
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }

                    val subtitle = TextView(this@MealPlannerActivity).apply {
                        textSize = 12f
                        setTextColor(android.graphics.Color.rgb(116, 119, 125))
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding(0, dp(5), 0, 0)
                    }

                    row.addView(title)
                    row.addView(subtitle)

                    holder = title to subtitle
                    row.tag = holder
                }

                holder.first.text = recipe.name
                holder.second.text =
                    "${recipe.category} • ${recipe.prepMinutes + recipe.cookMinutes} menit • ${recipe.difficulty}"

                return row
            }
        }

        recipeList.adapter = adapter

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Resep • $meal")
            .setView(container)
            .setNegativeButton("Batal", null)
            .create()

        var searchJob: kotlinx.coroutines.Job? = null

        fun searchRecipes(query: String) {
            searchJob?.cancel()

            searchJob = lifecycleScope.launch {
                if (query.isNotBlank()) {
                    kotlinx.coroutines.delay(250)
                }

                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        database.recipeDao().searchForPlanner(
                            query.trim(),
                            if (query.isBlank()) 30 else Int.MAX_VALUE
                        )
                    }
                }

                if (searchInput.text.toString() == query) {
                    result.onSuccess { recipes ->
                        adapter.clear()
                        adapter.addAll(recipes)
                    }.onFailure {
                        showMessage("Gagal mencari resep.")
                    }
                }
            }
        }

        recipeList.setOnItemClickListener { _, _, position, _ ->
            val selectedRecipe = adapter.getItem(position)

            if (selectedRecipe != null) {
                dialog.dismiss()
                saveRecipe(meal, selectedRecipe)
            }
        }

        searchInput.addTextChangedListener(object :
            android.text.TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                searchRecipes(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })

        dialog.setOnDismissListener {
            searchJob?.cancel()
        }

        dialog.show()
        searchRecipes("")
    }

    private fun saveRecipe(meal: String, recipe: RecipeEntity) {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    mealRepository.saveMeal(
                        selectedDay,
                        meal,
                        recipe.id
                    )
                }
            }

            result.onSuccess {
                showMessage("Menu berhasil disimpan.")
                loadDay()
            }.onFailure {
                showMessage(it.message ?: "Gagal menyimpan menu.")
            }
        }
    }

    private fun removeRecipe(meal: String) {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    mealRepository.removeMeal(selectedDay, meal)
                }
            }

            result.onSuccess {
                showMessage("Menu berhasil dihapus.")
                loadDay()
            }.onFailure {
                showMessage("Gagal menghapus menu.")
            }
        }
    }

    private fun addWeekToShopping() {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val plans = mealRepository.getAll()

                    require(plans.isNotEmpty()) {
                        "Belum ada menu mingguan yang dipilih."
                    }

                    val recipes = plans.mapNotNull { plan ->
                        database.recipeDao().getById(plan.recipeId)
                    }

                    require(recipes.isNotEmpty()) {
                        "Resep dalam menu mingguan tidak ditemukan."
                    }

                    shoppingRepository.replaceFromWeeklyPlan(recipes)
                }
            }

            result.onSuccess { count ->
                showMessage(
                    "$count bahan berhasil disinkronkan ke Daftar Belanja."
                )
            }.onFailure {
                showMessage(
                    it.message ?: "Gagal menyinkronkan bahan menu mingguan."
                )
            }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
