package com.scalarun.backend.data.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime
import java.time.LocalDateTime

@Serializable
data class FriendDto(
    val id: String,
    val username: String,
    val email: String,
    val status: String, // PENDING, ACCEPTED, DECLINED
    val avatarUrl: String? = null
)

@Serializable
data class FriendRequestDto(
    val fromUserId: String,
    val fromUserName: String,
    val fromUserEmail: String,
    val createdAt: String,
    val avatarUrl: String? = null
)

@Serializable
data class UserSearchDto(
    val id: String,
    val username: String,
    val email: String,
    val friendshipStatus: String? = null, // null = not friends, PENDING, ACCEPTED
    val avatarUrl: String? = null
)

@Serializable
data class FriendRequestBody(
    val targetUserId: String
)

@Serializable
data class FriendProfileDto(
    val userId: String,
    val username: String,
    val totalDistanceKm: Double,
    val monthDistanceKm: Double,
    val totalRuns: Int,
    val achievements: List<String>,
    val avatarUrl: String? = null
)

object Friendships : Table() {
    val userId = uuid("user_id").references(Users.id)
    val friendId = uuid("friend_id").references(Users.id)
    val status = varchar("status", 20).default("PENDING") // PENDING, ACCEPTED, DECLINED
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }

    override val primaryKey = PrimaryKey(userId, friendId)
}
