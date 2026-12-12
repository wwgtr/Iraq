package com.quran.techcsl.data.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class Duaa(
    val id: String,
    val title: String,
    val text: String,
    val category: String,
    val source: String?,
    val benefits: String?,
    val imam: String?,
)

/** Loads the bundled `assets/data/duaas.json` (ported verbatim from the Flutter app's own file). */
object DuaaContent {
    @Volatile private var cached: List<Duaa>? = null

    suspend fun all(context: Context): List<Duaa> {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached ?: parse(context).also { cached = it }
        }
    }

    suspend fun categories(context: Context): List<String> =
        all(context).map { it.category }.distinct()

    private fun parse(context: Context): List<Duaa> {
        val text = context.assets.open("data/duaas.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val items = root.getJSONArray("items")
        return (0 until items.length()).map { i ->
            val it = items.getJSONObject(i)
            fun optStr(key: String): String? = it.optString(key, null.toString()).takeIf { v -> v != "null" }
            Duaa(
                id = it.getString("id"),
                title = it.getString("title"),
                text = it.getString("text"),
                category = it.optString("category", "dua"),
                source = optStr("source"),
                benefits = optStr("benefits"),
                imam = optStr("imam"),
            )
        }
    }
}
