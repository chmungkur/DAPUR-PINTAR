package com.dapurpintar.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dapurpintar.app.data.RecipeEntity
import com.dapurpintar.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecipeRepository(application)

    private val _recipes = MutableStateFlow<List<RecipeEntity>>(emptyList())
    val recipes = _recipes.asStateFlow()

    private val _status = MutableStateFlow("Menyiapkan koleksi resep...")
    val status = _status.asStateFlow()

    private val _randomRecipe = MutableSharedFlow<RecipeEntity>(
        extraBufferCapacity = 1
    )
    val randomRecipe = _randomRecipe.asSharedFlow()

    private var initialized = false
    private var initializing = false

    fun initialize() {
        if (initialized || initializing) return

        initializing = true

        viewModelScope.launch {
            try {
                repository.initialize()
                val result = repository.getFeaturedRecipes()
                _recipes.value = result
                _status.value = "${result.size} resep pilihan • Tersedia offline"
                initialized = true
            } catch (error: Exception) {
                _status.value = error.message ?: "Gagal memuat resep."
            } finally {
                initializing = false
            }
        }
    }

    fun search(query: String) {
        viewModelScope.launch {
            try {
                loadRecipes(query)
            } catch (error: Exception) {
                _status.value = error.message ?: "Pencarian gagal."
            }
        }
    }

    private suspend fun loadRecipes(query: String) {
        val result = if (query.isBlank()) {
            repository.getFeaturedRecipes()
        } else {
            repository.getRecipes(query)
        }

        _recipes.value = result
        _status.value = if (result.isEmpty()) {
            "Resep tidak ditemukan."
        } else {
            "${result.size} resep ${if (query.isBlank()) "pilihan" else "ditemukan"} • Tersedia offline"
        }
    }

    fun chooseRandomRecipe() {
        viewModelScope.launch {
            try {
                val recipe = repository.getRandomRecipe()

                if (recipe == null) {
                    _status.value = "Belum ada resep yang tersedia."
                } else {
                    _randomRecipe.emit(recipe)
                }
            } catch (error: Exception) {
                _status.value = error.message ?: "Gagal memilih resep."
            }
        }
    }

    fun updateRecipes() {
        viewModelScope.launch {
            _status.value = "Memeriksa pembaruan..."

            val result = repository.updateRecipes()

            result.onSuccess { count ->
                _status.value = "$count resep berhasil diperbarui."
                search("")
            }.onFailure { error ->
                _status.value = error.message ?: "Pembaruan gagal."
            }
        }
    }
}
