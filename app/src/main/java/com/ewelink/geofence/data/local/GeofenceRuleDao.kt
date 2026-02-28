package com.ewelink.geofence.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ewelink.geofence.data.models.GeofenceRule
import kotlinx.coroutines.flow.Flow

@Dao
interface GeofenceRuleDao {

    @Query("SELECT * FROM geofence_rules ORDER BY id ASC")
    fun getAllRules(): Flow<List<GeofenceRule>>

    @Query("SELECT * FROM geofence_rules WHERE isActive = 1")
    suspend fun getActiveRules(): List<GeofenceRule>

    @Query("SELECT * FROM geofence_rules WHERE id = :id LIMIT 1")
    suspend fun getRuleById(id: Int): GeofenceRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: GeofenceRule): Long

    @Update
    suspend fun updateRule(rule: GeofenceRule)

    @Delete
    suspend fun deleteRule(rule: GeofenceRule)

    @Query("UPDATE geofence_rules SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Int, active: Boolean)
}
