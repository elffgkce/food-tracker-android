package com.elffgkce.foodtracker.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.elffgkce.foodtracker.R
import com.elffgkce.foodtracker.data.DateUtils
import com.elffgkce.foodtracker.data.Meal
import com.elffgkce.foodtracker.databinding.ItemMealBinding

class MealAdapter : ListAdapter<Meal, MealAdapter.MealViewHolder>(DIFF) {

    class MealViewHolder(val binding: ItemMealBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MealViewHolder {
        val binding = ItemMealBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MealViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MealViewHolder, position: Int) {
        val meal = getItem(position)
        val context = holder.itemView.context
        val b = holder.binding

        val nameRes = foodNameRes(meal.foodKey)
        val name = if (nameRes != 0) context.getString(nameRes)
        else meal.foodKey.replaceFirstChar { it.uppercase() }

        val healthColor = ContextCompat.getColor(context, healthColorRes(meal.health))
        b.textInitial.text = name.first().uppercase()
        b.textInitial.setTextColor(healthColor)
        b.textInitial.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(healthColor, 48))

        b.textName.text = name
        b.textDetail.text = context.getString(
            R.string.meal_detail, meal.portion, meal.grams, DateUtils.time(meal.timestamp)
        )
        b.textKcal.text = context.getString(R.string.meal_kcal, meal.calories)
    }

    private fun foodNameRes(key: String): Int = when (key) {
        "hamburger" -> R.string.food_hamburger
        "pizza" -> R.string.food_pizza
        "makarna" -> R.string.food_makarna
        "mercimek" -> R.string.food_mercimek
        "salata" -> R.string.food_salata
        else -> 0
    }

    private fun healthColorRes(health: String): Int = when (health) {
        "good" -> R.color.health_good
        "warn" -> R.color.health_warn
        else -> R.color.health_bad
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Meal>() {
            override fun areItemsTheSame(old: Meal, new: Meal) = old.id == new.id
            override fun areContentsTheSame(old: Meal, new: Meal) = old == new
        }
    }
}