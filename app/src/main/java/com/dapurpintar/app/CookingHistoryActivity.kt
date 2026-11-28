package com.dapurpintar.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.CookingHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CookingHistoryActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private lateinit var tvCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cooking_history)

        container = findViewById(R.id.historyContainer)
        tvCount = findViewById(R.id.tvHistoryCount)

        findViewById<TextView>(R.id.btnDeleteHistory).setOnClickListener {
            confirmDeleteAll()
        }

        loadHistory()
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized) loadHistory()
    }

    private fun loadHistory() {
        lifecycleScope.launch {
            try {
                val history = withContext(Dispatchers.IO) {
                    AppDatabase.get(applicationContext)
                        .cookingHistoryDao()
                        .getAll()
                }

                showHistory(history)

            } catch (error: Exception) {
                tvCount.text = "Riwayat belum dapat dimuat."
            }
        }
    }

    private fun showHistory(items: List<CookingHistoryEntity>) {
        container.removeAllViews()
        tvCount.text = "Total ${items.size} resep selesai dimasak"

        if (items.isEmpty()) {
            val empty = TextView(this).apply {
                text = "🍳\n\nBelum Ada Riwayat Memasak\n\nResep yang selesai Anda masak akan muncul di sini."
                textSize = 14f
                setTextColor(Color.rgb(116, 119, 125))
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(32), dp(24), dp(32))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(255, 249, 242))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.rgb(233, 222, 210))
                }
            }

            container.addView(empty)
            return
        }

        val formatter = SimpleDateFormat(
            "dd MMMM yyyy • HH:mm",
            Locale("id", "ID")
        )

        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(17), dp(18), dp(17))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.rgb(233, 222, 210))
                }
                elevation = dp(3).toFloat()
                isClickable = true
                isFocusable = true
                contentDescription = "Buka detail resep ${item.recipeName}"
                setOnClickListener {
                    val intent = Intent(
                        this@CookingHistoryActivity,
                        RecipeDetailActivity::class.java
                    )
                    intent.putExtra("recipe_id", item.recipeId)
                    startActivity(intent)
                }
            }

            val label = TextView(this).apply {
                text = "RESEP SELESAI"
                textSize = 10f
                setTextColor(Color.rgb(57, 150, 107))
                typeface = androidx.core.content.res.ResourcesCompat.getFont(this@CookingHistoryActivity, R.font.inter_bold)
            }

            val name = TextView(this).apply {
                text = item.recipeName
                textSize = 17f
                setTextColor(Color.rgb(48, 52, 59))
                typeface = androidx.core.content.res.ResourcesCompat.getFont(this@CookingHistoryActivity, R.font.inter_bold)
                setPadding(0, dp(7), 0, 0)
            }

            val date = TextView(this).apply {
                text = "Selesai: ${formatter.format(Date(item.completedAt))}"
                textSize = 12f
                setTextColor(Color.rgb(116, 119, 125))
                setPadding(0, dp(8), 0, 0)
            }

            card.addView(label)
            card.addView(name)
            card.addView(date)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(13)
            container.addView(card, params)
        }
    }

    private fun confirmDeleteAll() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Semua Riwayat?")
            .setMessage("Semua catatan riwayat memasak akan dihapus. Data resep dan Favorit tetap aman.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            AppDatabase.get(applicationContext)
                                .cookingHistoryDao()
                                .deleteAll()
                        }
                        loadHistory()
                        Toast.makeText(
                            this@CookingHistoryActivity,
                            "Riwayat berhasil dihapus.",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (error: Exception) {
                        Toast.makeText(
                            this@CookingHistoryActivity,
                            "Riwayat gagal dihapus.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }

    private fun cardBackground(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(235, 231, 224))
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
