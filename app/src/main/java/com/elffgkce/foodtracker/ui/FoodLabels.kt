package com.elffgkce.foodtracker.ui

import android.content.Context
import com.elffgkce.foodtracker.R

object FoodLabels {

    fun name(context: Context, key: String): String {
        val res = when (key) {
            "hamburger" -> R.string.food_hamburger
            "pizza" -> R.string.food_pizza
            "makarna" -> R.string.food_makarna
            "mercimek" -> R.string.food_mercimek
            "salata" -> R.string.food_salata
            else -> 0
        }
        return if (res != 0) context.getString(res) else key.replaceFirstChar { it.uppercase() }
    }

    fun mealType(context: Context, code: String): String = context.getString(
        when (code) {
            "breakfast" -> R.string.meal_breakfast
            "lunch" -> R.string.meal_lunch
            "dinner" -> R.string.meal_dinner
            else -> R.string.meal_snack
        }
    )
}