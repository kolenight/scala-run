package com.runsocial.app.data.local.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.runsocial.app.domain.model.GhostPoint
import com.runsocial.app.domain.model.RoutePoint
import com.runsocial.app.domain.model.RunStatus
import com.runsocial.app.domain.model.SyncStatus
import com.runsocial.app.domain.model.UserLevel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class Converters @Inject constructor() {
    
    private val gson = Gson()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    
    // LocalDateTime
    @TypeConverter
    fun fromLocalDateTime(dateTime: LocalDateTime?): String? {
        return dateTime?.format(dateFormatter)
    }
    
    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? {
        return value?.let { LocalDateTime.parse(it, dateFormatter) }
    }
    
    // RunStatus
    @TypeConverter
    fun fromRunStatus(status: RunStatus): String = status.name
    
    @TypeConverter
    fun toRunStatus(value: String): RunStatus = RunStatus.valueOf(value)
    
    // SyncStatus
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name
    
    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
    
    // UserLevel
    @TypeConverter
    fun fromUserLevel(level: UserLevel): String = level.name
    
    @TypeConverter
    fun toUserLevel(value: String): UserLevel = UserLevel.valueOf(value)
    
    // RoutePoint List
    @TypeConverter
    fun fromRoutePointList(points: List<RoutePoint>): String {
        return gson.toJson(points)
    }
    
    @TypeConverter
    fun toRoutePointList(json: String): List<RoutePoint> {
        val type = object : TypeToken<List<RoutePoint>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
    
    // GhostPoint List
    @TypeConverter
    fun fromGhostPointList(points: List<GhostPoint>): String {
        return gson.toJson(points)
    }
    
    @TypeConverter
    fun toGhostPointList(json: String): List<GhostPoint> {
        val type = object : TypeToken<List<GhostPoint>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
}
