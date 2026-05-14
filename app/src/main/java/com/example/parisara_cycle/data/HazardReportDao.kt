package com.example.parisara_cycle.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HazardReportDao {
    @Query("SELECT * FROM hazard_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<HazardReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: HazardReport)
    
    @Query("DELETE FROM hazard_reports WHERE id = :reportId")
    suspend fun deleteReport(reportId: Int)
}
