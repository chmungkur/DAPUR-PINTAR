package com.dapurpintar.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.data.ShoppingListEntity

class ShoppingListAdapter(
    private val onChecked: (ShoppingListEntity, Boolean) -> Unit,
    private val onDelete: (ShoppingListEntity) -> Unit
) : RecyclerView.Adapter<ShoppingListAdapter.ViewHolder>() {

    private val items = mutableListOf<ShoppingListEntity>()

    fun submitItems(data: List<ShoppingListEntity>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_shopping_list, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val checkBox: CheckBox = view.findViewById(R.id.cbIngredient)
        private val quantity: TextView = view.findViewById(R.id.tvIngredientQuantity)
        private val source: TextView = view.findViewById(R.id.tvIngredientSource)
        private val delete: Button = view.findViewById(R.id.btnDeleteIngredient)

        fun bind(item: ShoppingListEntity) {
            checkBox.setOnCheckedChangeListener(null)
            checkBox.text = item.ingredient
            checkBox.isChecked = item.isPurchased
            checkBox.alpha = if (item.isPurchased) 0.55f else 1f

            quantity.text = item.quantityText.ifBlank { "Jumlah belum ditentukan" }

            source.text = item.sourceRecipeName
                ?.let { "Sumber: $it" }
                ?: "Bahan tambahan"

            checkBox.setOnCheckedChangeListener { _, checked ->
                onChecked(item, checked)
            }

            delete.setOnClickListener {
                onDelete(item)
            }
        }
    }
}
