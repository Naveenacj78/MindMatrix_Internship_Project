package com.example.parisara_cycle.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserImpactDao {
    @Query("SELECT * FROM user_impact ORDER BY date DESC")
    fun getAllImpacts(): Flow<List<UserImpact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpact(impact: UserImpact)

    @Query("SELECT SUM(distance) FROM user_impact")
    fun getTotalDistance(): Flow<Double?>

    @Query("SELECT SUM(co2Saved) FROM user_impact")
    fun getTotalCo2Saved(): Flow<Double?>
}
