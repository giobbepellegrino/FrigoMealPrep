package com.giobbe.frigomealprep

import org.json.JSONObject

data class ParsedRecipe(
    val title: String,
    val ingredients: List<String>,
)

/**
 * Estrae titolo e ingredienti da una pagina HTML cercando i dati JSON-LD
 * (schema.org/Recipe). Logica pura, testabile con unit test JVM.
 */
object RecipeParser {

    private val titleTag = Regex(
        "<title[^>]*>(.*?)</title>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val ldJsonBlock = Regex(
        "<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun parse(html: String): ParsedRecipe? {
        val fallbackTitle = titleTag.find(html)?.groupValues?.get(1)?.trim().orEmpty()
        for (match in ldJsonBlock.findAll(html)) {
            val recipe = parseBlock(match.groupValues[1], fallbackTitle) ?: continue
            if (recipe.title.isNotBlank() || recipe.ingredients.isNotEmpty()) return recipe
        }
        return null
    }

    private fun parseBlock(raw: String, fallbackTitle: String): ParsedRecipe? {
        val obj = try {
            JSONObject(raw.trim())
        } catch (_: Exception) {
            null
        } ?: return null

        val candidates = mutableListOf<JSONObject>()
        val graph = obj.optJSONArray("@graph")
        if (graph != null) {
            for (i in 0 until graph.length()) {
                graph.optJSONObject(i)?.let { candidates.add(it) }
            }
        } else {
            candidates.add(obj)
        }

        var title = fallbackTitle
        var foundRecipe = false
        val ingredients = mutableListOf<String>()

        for (candidate in candidates) {
            if (!isRecipeCandidate(candidate)) continue
            foundRecipe = true
            candidate.optString("name").takeIf { it.isNotBlank() }?.let { title = it }
            val arr = candidate.optJSONArray("recipeIngredient")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val ingredient = arr.optString(i).trim()
                    if (ingredient.isNotEmpty()) ingredients.add(ingredient)
                }
            }
        }

        return if (foundRecipe || ingredients.isNotEmpty()) ParsedRecipe(title, ingredients) else null
    }

    private fun isRecipeCandidate(candidate: JSONObject): Boolean {
        if (candidate.has("recipeIngredient")) return true
        val type = when (val raw = candidate.opt("@type")) {
            is String -> raw
            is List<*> -> raw.firstOrNull() as? String
            else -> null
        }
        return type != null && type.contains("Recipe", ignoreCase = true)
    }
}
