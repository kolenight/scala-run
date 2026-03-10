package com.runsocial.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class InstantInviteMessage(
    @SerializedName("type") val type: String, // "INVITE", "ACCEPT", "DECLINE", "MEETING_CREATED"
    @SerializedName("initiatorId") val initiatorId: String,
    @SerializedName("initiatorName") val initiatorName: String? = null,
    @SerializedName("targetId") val targetId: String? = null,
    @SerializedName("meetingId") val meetingId: String? = null
)
