package com.elffgkce.foodtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Int = 1,
    val age: Int,
    val heightCm: Int,
    val weightKg: Double,
    val isMale: Boolean,
    val activityLevel: Int,
    val dailyGoal: Int
)