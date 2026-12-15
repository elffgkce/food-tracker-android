package com.elffgkce.foodtracker.data

import android.content.Context
import org.json.JSONObject

object NutritionRepository {

    @Volatile
    private var cache: Map<String, FoodInfo>? = null

    fun get(context: Context, key: String): FoodInfo? = load(context)[key]

    fun load(context: Context): Map<String, FoodInfo> =
        cache ?: synchronized(this) {
            cache ?: parse(context).also { cache = it }
        }

    private fun parse(context: Context): Map<String, FoodInfo> {
        val text = context.assets.open("nutrition.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val root = JSONObject(text)

        return root.keys().asSequence().associateWith { key ->
            val item = root.getJSONObject(key)
            FoodInfo(
                key = key,
                portionGrams = item.getInt("portion_g"),
                kcalPer100g = item.getInt("kcal_100g"),
                health = healthCode(item.getString("health")),
                advice = item.getString("advice"),
                alternative = item.getString("alternative")
            )
        }
    }

    private fun healthCode(label: String): String = when (label) {
        "Sağlıklı" -> "good"
        "Dikkatli" -> "warn"
        else -> "bad"
    }
}