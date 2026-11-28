package com.dapurpintar.app.data.validation

import com.dapurpintar.app.data.RecipeEntity

object RecipeValidator {

    private val validDifficulties = setOf(
        "Mudah",
        "Sedang",
        "Sulit"
    )

    fun validate(recipe: RecipeEntity): String? {

        if (recipe.id.isBlank()) {
            return "ID resep tidak boleh kosong."
        }

        if (recipe.name.isBlank()) {
            return "Nama resep wajib diisi."
        }

        if (recipe.category.isBlank()) {
            return "Kategori resep wajib dipilih."
        }

        if (recipe.description.isBlank()) {
            return "Deskripsi resep wajib diisi."
        }

        if (recipe.prepMinutes < 0 || recipe.cookMinutes < 0) {
            return "Waktu memasak tidak boleh negatif."
        }

        if (recipe.prepMinutes > 1440 || recipe.cookMinutes > 1440) {
            return "Waktu memasak maksimal 1440 menit."
        }

        if (recipe.difficulty.trim() !in validDifficulties) {
            return "Tingkat kesulitan harus Mudah, Sedang, atau Sulit."
        }

        if (recipe.ingredients.isBlank()) {
            return "Bahan-bahan resep wajib diisi."
        }

        if (recipe.steps.isBlank()) {
            return "Langkah memasak wajib diisi."
        }

        if (recipe.servings !in 1..100) {
            return "Jumlah porsi harus antara 1 sampai 100."
        }

        return null
    }
}
