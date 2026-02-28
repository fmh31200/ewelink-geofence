package com.ewelink.geofence.data.repository

import com.ewelink.geofence.data.local.GeofenceRuleDao
import com.ewelink.geofence.data.models.GeofenceRule
import kotlinx.coroutines.flow.Flow

class GeofenceRepository(private val dao: GeofenceRuleDao) {

    val allRules: Flow<List<GeofenceRule>> = dao.getAllRules()

    suspend fun getActiveRules(): List<GeofenceRule> = dao.getActiveRules()

    suspend fun addRule(rule: GeofenceRule): Long = dao.insertRule(rule)

    suspend fun updateRule(rule: GeofenceRule) = dao.updateRule(rule)

    suspend fun deleteRule(rule: GeofenceRule) = dao.deleteRule(rule)

    suspend fun setActive(id: Int, active: Boolean) = dao.setActive(id, active)

    suspend fun getRuleById(id: Int) = dao.getRuleById(id)
}
