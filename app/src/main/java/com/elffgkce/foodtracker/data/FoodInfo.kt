package com.elffgkce.foodtracker.data

import kotlin.math.roundToInt

data class FoodInfo(
    val key: String,
    val portionGrams: Int,
    val kcalPer100g: Int,
    val health: String,
    val advice: String,
    val alternative: String
) {
    fun caloriesFor(grams: Int): Int = (grams * kcalPer100g / 100.0).roundToInt()
}