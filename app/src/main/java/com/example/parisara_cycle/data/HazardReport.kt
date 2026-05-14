package com.example.parisara_cycle.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hazard_reports")
data class HazardReport(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val type: String,
    val severity: Float,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)
