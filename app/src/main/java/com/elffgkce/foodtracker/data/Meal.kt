package com.elffgkce.foodtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meals")
data class Meal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodKey: String,
    val portion: String,
    val grams: Int,
    val calories: Int,
    val health: String,
    val confidence: Float,
    val date: String,
    val timestamp: Long,
    val mealType: String
)