package com.runsocial.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.runsocial.app.data.local.db.Converters
import com.runsocial.app.domain.model.User
import com.runsocial.app.domain.model.UserLevel
import java.time.LocalDateTime

@Entity(tableName = "users")
@TypeConverters(Converters::class)
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?,
    val level: UserLevel,
    val totalDistanceMeters: Double,
    val totalTimeMillis: Long,
    val totalRuns: Int,
    val weeklyDistanceMeters: Double,
    val monthlyDistanceMeters: Double,
    val createdAt: LocalDateTime
) {
    fun toDomain(): User {
        return User(
            id = id,
            email = email,
            displayName = displayName,
            avatarUrl = avatarUrl,
            level = level,
            totalDistanceMeters = totalDistanceMeters,
            totalTimeMillis = totalTimeMillis,
            totalRuns = totalRuns,
            weeklyDistanceMeters = weeklyDistanceMeters,
            monthlyDistanceMeters = monthlyDistanceMeters,
            createdAt = createdAt
        )
    }
    
    companion object {
        fun fromDomain(user: User): UserEntity {
            return UserEntity(
                id = user.id,
                email = user.email,
                displayName = user.displayName,
                avatarUrl = user.avatarUrl,
                level = user.level,
                totalDistanceMeters = user.totalDistanceMeters,
                totalTimeMillis = user.totalTimeMillis,
                totalRuns = user.totalRuns,
                weeklyDistanceMeters = user.weeklyDistanceMeters,
                monthlyDistanceMeters = user.monthlyDistanceMeters,
                createdAt = user.createdAt
            )
        }
    }
}
