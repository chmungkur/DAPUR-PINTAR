package com.dapurpintar.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import com.dapurpintar.app.data.RecipeEntity

class RecipeAdapter(
    private val onClick: (RecipeEntity) -> Unit
) : ListAdapter<RecipeEntity, RecipeAdapter.Holder>(DIFF_CALLBACK) {

    fun submit(list: List<RecipeEntity>) {
        submitList(list)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recipe, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class Holder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {

        fun bind(
            item: RecipeEntity,
            onClick: (RecipeEntity) -> Unit
        ) {
            itemView.findViewById<TextView>(R.id.tvCategory).text =
                item.category.uppercase()

            itemView.findViewById<TextView>(R.id.tvName).text =
                item.name

            itemView.findViewById<TextView>(R.id.tvMeta).text =
                "${item.prepMinutes + item.cookMinutes} menit • ${item.difficulty}"

            itemView.findViewById<TextView>(R.id.tvDescription).text =
                item.description

            itemView.setOnClickListener {
                onClick(item)
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK =
            object : DiffUtil.ItemCallback<RecipeEntity>() {

                override fun areItemsTheSame(
                    oldItem: RecipeEntity,
                    newItem: RecipeEntity
                ): Boolean {
                    return oldItem.id == newItem.id
                }

                override fun areContentsTheSame(
                    oldItem: RecipeEntity,
                    newItem: RecipeEntity
                ): Boolean {
                    return oldItem == newItem
                }
            }
    }
}
