package com.dapurpintar.app.ui.home

import android.os.Bundle
import android.content.Intent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dapurpintar.app.MainActivity
import com.dapurpintar.app.MealPlannerActivity
import com.dapurpintar.app.R
import com.dapurpintar.app.RecipeAdapter
import com.dapurpintar.app.ShoppingListActivity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var viewModel: HomeViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[HomeViewModel::class.java]

        val status = view.findViewById<TextView>(R.id.tvStatus)
        val search = view.findViewById<EditText>(R.id.etSearch)

        val adapter = RecipeAdapter { recipe ->
            (requireActivity() as MainActivity).openRecipe(recipe.id)
        }

        view.findViewById<RecyclerView>(R.id.rvRecipes).apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
            isNestedScrollingEnabled = false
        }

        view.findViewById<MaterialButton>(R.id.btnOpenShoppingList)
            .setOnClickListener {
                startActivity(Intent(requireContext(), ShoppingListActivity::class.java))
            }

        view.findViewById<MaterialButton>(R.id.btnOpenMealPlanner)
            .setOnClickListener {
                startActivity(Intent(requireContext(), MealPlannerActivity::class.java))
            }

        view.findViewById<MaterialButton>(R.id.btnUpdate)
            .setOnClickListener { viewModel.updateRecipes() }

        view.findViewById<MaterialButton>(R.id.btnRandomRecipe)
            .setOnClickListener { viewModel.chooseRandomRecipe() }

        search.setOnEditorActionListener { _, _, _ ->
            viewModel.search(search.text?.toString().orEmpty())
            true
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.recipes.collect { adapter.submit(it) }
                }

                launch {
                    viewModel.status.collect { status.text = it }
                }

                launch {
                    viewModel.randomRecipe.collect {
                        (requireActivity() as MainActivity).openRecipe(it.id)
                    }
                }
            }
        }

        viewModel.initialize()
    }
}
