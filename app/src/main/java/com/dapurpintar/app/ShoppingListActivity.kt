package com.dapurpintar.app

import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.data.repository.ShoppingListRepository
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShoppingListActivity : AppCompatActivity() {

    private lateinit var repository: ShoppingListRepository
    private lateinit var adapter: ShoppingListAdapter
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var etIngredient: EditText
    private lateinit var etQuantity: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shopping_list)

        repository = ShoppingListRepository(applicationContext)

        tvSummary = findViewById(R.id.tvShoppingSummary)
        tvEmpty = findViewById(R.id.tvShoppingEmpty)
        etIngredient = findViewById(R.id.etShoppingIngredient)
        etQuantity = findViewById(R.id.etShoppingQuantity)

        adapter = ShoppingListAdapter(
            onChecked = { item, checked ->
                lifecycleScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            repository.setPurchased(item.id, checked)
                        }
                    }.onSuccess {
                        loadItems()
                    }.onFailure {
                        showMessage("Gagal memperbarui status bahan.")
                    }
                }
            },
            onDelete = { item ->
                lifecycleScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            repository.deleteItem(item.id)
                        }
                    }.onSuccess {
                        loadItems()
                    }.onFailure {
                        showMessage("Gagal menghapus bahan.")
                    }
                }
            }
        )

        findViewById<RecyclerView>(R.id.rvShoppingList).apply {
            layoutManager = LinearLayoutManager(this@ShoppingListActivity)
            adapter = this@ShoppingListActivity.adapter
        }

        val shoppingForm = findViewById<android.widget.LinearLayout>(R.id.llShoppingForm)
        val toggleShoppingForm = findViewById<MaterialButton>(R.id.btnToggleShoppingForm)

        toggleShoppingForm.setOnClickListener {
            val isVisible = shoppingForm.visibility == android.view.View.VISIBLE
            shoppingForm.visibility = if (isVisible) android.view.View.GONE else android.view.View.VISIBLE
            toggleShoppingForm.text = if (isVisible) "+ Tambah" else "Tutup"
        }

        findViewById<MaterialButton>(R.id.btnAddShoppingItem)
            .setOnClickListener { addManualItem() }

        findViewById<MaterialButton>(R.id.btnClearPurchased)
            .setOnClickListener { clearPurchased() }

        findViewById<MaterialButton>(R.id.btnBackShopping)
            .setOnClickListener { finish() }

        loadItems()
    }

    private fun addManualItem() {
        val ingredient = etIngredient.text?.toString().orEmpty().trim()
        val quantity = etQuantity.text?.toString().orEmpty().trim()

        if (ingredient.isBlank()) {
            etIngredient.error = "Masukkan nama bahan."
            etIngredient.requestFocus()
            return
        }

        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    repository.addManual(ingredient, quantity)
                }
            }

            result.onSuccess {
                etIngredient.text?.clear()
                etQuantity.text?.clear()
                showMessage("Bahan berhasil ditambahkan.")
                loadItems()
            }.onFailure {
                showMessage(it.message ?: "Gagal menambahkan bahan.")
            }
        }
    }

    private fun clearPurchased() {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    repository.clearPurchased()
                }
            }

            result.onSuccess { count ->
                showMessage("$count bahan yang sudah dibeli dihapus.")
                loadItems()
            }.onFailure {
                showMessage("Gagal membersihkan daftar.")
            }
        }
    }

    private fun loadItems() {
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    repository.getAll()
                }
            }

            result.onSuccess { items ->
                adapter.submitItems(items)

                val purchased = items.count { it.isPurchased }
                val pending = items.size - purchased

                tvSummary.text = "$pending belum dibeli • $purchased sudah dibeli"
                tvEmpty.visibility =
                    if (items.isEmpty()) android.view.View.VISIBLE
                    else android.view.View.GONE
            }.onFailure {
                showMessage("Gagal memuat daftar belanja.")
            }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
