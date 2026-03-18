package com.scalarun.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class FriendDto(
    val id: String,
    val username: String,
    val email: String,
    val status: String,
    @SerializedName("avatarUrl") val avatarUrl: String? = null
)

data class FriendRequestDto(
    @SerializedName("fromUserId") val fromUserId: String,
    @SerializedName("fromUserName") val fromUserName: String,
    @SerializedName("fromUserEmail") val fromUserEmail: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("avatarUrl") val avatarUrl: String? = null
)

data class UserSearchDto(
    val id: String,
    val username: String,
    val email: String,
    @SerializedName("friendshipStatus") val friendshipStatus: String?,
    @SerializedName("avatarUrl") val avatarUrl: String? = null
)

data class FriendRequestBody(
    val targetUserId: String
)

data class FriendProfileDto(
    @SerializedName("userId") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("totalDistanceKm") val totalDistanceKm: Double,
    @SerializedName("monthDistanceKm") val monthDistanceKm: Double,
    @SerializedName("totalRuns") val totalRuns: Int,
    @SerializedName("achievements") val achievements: List<String>,
    @SerializedName("avatarUrl") val avatarUrl: String? = null
)
