package com.runsocial.app.data.remote.dto

data class MeetingInvitationDto(
    val id: String,
    val meetingId: String,
    val meetingTitle: String,
    val inviterId: String,
    val inviterName: String,
    val status: String,
    val createdAt: String
)

data class CreateInvitationRequest(
    val friendId: String
)
