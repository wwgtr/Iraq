package com.quran.techcsl.data.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AdhkarItem(
    val id: String,
    val text: String,
    val repeat: Int,
    val reference: String?,
    val isQuran: Boolean,
    val order: Int,
)

data class AdhkarCategory(
    val id: String,
    val title: String,
    val icon: String?,
    val items: List<AdhkarItem>,
)

/** Loads the bundled `assets/data/adhkar.json` (ported verbatim from the Flutter app's own file). */
object AdhkarContent {
    @Volatile private var cached: List<AdhkarCategory>? = null

    suspend fun categories(context: Context): List<AdhkarCategory> {
        cached?.let { return it }
        return withContext(Dispatchers.IO) {
            cached ?: parse(context).also { cached = it }
        }
    }

    private fun parse(context: Context): List<AdhkarCategory> {
        val text = context.assets.open("data/adhkar.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val cats = root.getJSONArray("categories")
        return (0 until cats.length()).map { i ->
            val c = cats.getJSONObject(i)
            val itemsArr = c.getJSONArray("items")
            val items = (0 until itemsArr.length()).map { j ->
                val it = itemsArr.getJSONObject(j)
                AdhkarItem(
                    id = it.getString("id"),
                    text = it.getString("text"),
                    repeat = it.optInt("repeat", 1),
                    reference = it.optString("reference", null.toString()).takeIf { r -> r != "null" },
                    isQuran = it.optBoolean("isQuran", false),
                    order = it.optInt("order", j),
                )
            }.sortedBy { it.order }
            AdhkarCategory(
                id = c.getString("id"),
                title = c.getString("title"),
                icon = c.optString("icon", null.toString()).takeIf { it != "null" },
                items = items,
            )
        }
    }
}
