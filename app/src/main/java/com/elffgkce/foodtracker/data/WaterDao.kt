package com.elffgkce.foodtracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {

    @Insert
    suspend fun insert(entry: WaterEntry)

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water WHERE date = :date")
    fun observeTotal(date: String): Flow<Int>

    @Query("SELECT * FROM water WHERE date BETWEEN :from AND :to")
    fun observeBetween(from: String, to: String): Flow<List<WaterEntry>>

    @Query("DELETE FROM water WHERE id = (SELECT id FROM water WHERE date = :date ORDER BY timestamp DESC LIMIT 1)")
    suspend fun deleteLast(date: String)
}