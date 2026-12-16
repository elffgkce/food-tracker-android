package com.elffgkce.foodtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

    @Insert
    suspend fun insert(meal: Meal): Long

    @Delete
    suspend fun delete(meal: Meal)

    @Query("SELECT * FROM meals WHERE date = :date ORDER BY timestamp DESC")
    fun observeByDate(date: String): Flow<List<Meal>>

    @Query("SELECT * FROM meals WHERE date BETWEEN :from AND :to")
    fun observeBetween(from: String, to: String): Flow<List<Meal>>
}