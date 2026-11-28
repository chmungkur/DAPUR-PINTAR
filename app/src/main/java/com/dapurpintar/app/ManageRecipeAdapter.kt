package com.dapurpintar.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.data.RecipeEntity
import com.google.android.material.button.MaterialButton

class ManageRecipeAdapter(
    private val onOpen: (RecipeEntity) -> Unit,
    private val onEdit: (RecipeEntity) -> Unit,
    private val onDelete: (RecipeEntity) -> Unit
) : RecyclerView.Adapter<ManageRecipeAdapter.Holder>() {

    private val items = mutableListOf<RecipeEntity>()

    fun submitList(recipes: List<RecipeEntity>) {
        items.clear()
        items.addAll(recipes)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_manage_recipe, parent, false)
        return Holder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position], onOpen, onEdit, onDelete)
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {

        fun bind(
            recipe: RecipeEntity,
            onOpen: (RecipeEntity) -> Unit,
            onEdit: (RecipeEntity) -> Unit,
            onDelete: (RecipeEntity) -> Unit
        ) {
            itemView.findViewById<TextView>(R.id.tvManageRecipeName).text = recipe.name
            itemView.findViewById<TextView>(R.id.tvManageRecipeCategory).text =
                "${recipe.category} • ${recipe.prepMinutes + recipe.cookMinutes} menit"

            itemView.findViewById<TextView>(R.id.tvManageRecipeFavorite).text =
                if (recipe.isFavorite) "★ Favorit" else "Resep"

            itemView.setOnClickListener { onOpen(recipe) }

            itemView.findViewById<MaterialButton>(R.id.btnEditRecipe)
                .setOnClickListener { onEdit(recipe) }

            itemView.findViewById<MaterialButton>(R.id.btnDeleteRecipe)
                .setOnClickListener { onDelete(recipe) }
        }
    }
}
