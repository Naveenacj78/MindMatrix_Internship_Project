package com.example.parisara_cycle.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_impact")
data class UserImpact(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String,
    val distance: Double,
    val co2Saved: Double
)
