package com.elffgkce.foodtracker.data

import kotlin.math.roundToInt

object CalorieCalculator {

    private val activityFactors = doubleArrayOf(1.2, 1.375, 1.55, 1.725, 1.9)

    fun bmr(age: Int, heightCm: Int, weightKg: Double, isMale: Boolean): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return if (isMale) base + 5 else base - 161
    }

    fun dailyGoal(
        age: Int,
        heightCm: Int,
        weightKg: Double,
        isMale: Boolean,
        activityLevel: Int
    ): Int {
        val factor = activityFactors[activityLevel.coerceIn(0, activityFactors.lastIndex)]
        val total = bmr(age, heightCm, weightKg, isMale) * factor
        return (total / 10).roundToInt() * 10
    }
}