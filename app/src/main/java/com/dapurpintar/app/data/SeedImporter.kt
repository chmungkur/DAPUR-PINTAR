package com.dapurpintar.app.data

import android.content.Context
import com.dapurpintar.app.data.validation.RecipeValidator
import org.json.JSONArray

object SeedImporter {

    fun readAssets(context: Context): List<RecipeEntity> {
        val json = context.assets.open("recipes_seed.json")
            .bufferedReader()
            .use { it.readText() }

        return parseRecipes(json)
    }

    fun parseRecipes(json: String): List<RecipeEntity> {
        val array = JSONArray(json)

        require(array.length() > 0) {
            "Paket resep tidak boleh kosong."
        }

        val recipes = mutableListOf<RecipeEntity>()
        val usedIds = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            val recipe = try {
                val o = array.getJSONObject(i)

                val ingredientsArray = o.getJSONArray("ingredients")
                val stepsArray = o.getJSONArray("steps")

                val ingredients = (0 until ingredientsArray.length())
                    .joinToString("\n") {
                        "• ${ingredientsArray.getString(it).trim()}"
                    }

                val steps = (0 until stepsArray.length())
                    .joinToString("\n\n") {
                        "${it + 1}. ${stepsArray.getString(it).trim()}"
                    }

                RecipeEntity(
                    id = o.getString("id").trim(),
                    name = o.getString("name").trim(),
                    category = o.getString("category").trim(),
                    description = o.getString("description").trim(),
                    prepMinutes = o.optInt("prepMinutes", 0),
                    cookMinutes = o.optInt("cookMinutes", 0),
                    difficulty = o.optString("difficulty", "Mudah").trim(),
                    ingredients = ingredients,
                    steps = steps,
                    servings = o.optInt("servings", 2)
                )
            } catch (e: Exception) {
                throw IllegalArgumentException(
                    "Format resep nomor ${i + 1} tidak valid: ${e.message}",
                    e
                )
            }

            require(usedIds.add(recipe.id)) {
                "ID resep '${recipe.id}' terduplikasi dalam paket impor."
            }

            val validationError = RecipeValidator.validate(recipe)

            require(validationError == null) {
                "Resep nomor ${i + 1} (${recipe.name}): $validationError"
            }

            recipes.add(recipe)
        }

        return recipes
    }
}
