package com.runsocial.backend.data.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime
import java.time.LocalDateTime

object MeetingInvitations : Table("meeting_invitations") {
    val id = uuid("id")
    val meetingId = uuid("meeting_id").references(Meetings.id)
    val inviterId = uuid("inviter_id").references(Users.id)
    val inviteeId = uuid("invitee_id").references(Users.id)
    val status = varchar("status", 20).default("PENDING") // PENDING, ACCEPTED, DECLINED
    val createdAt = datetime("created_at").default(LocalDateTime.now())

    override val primaryKey = PrimaryKey(id)
}

@Serializable
data class MeetingInvitationDto(
    val id: String,
    val meetingId: String,
    val meetingTitle: String,
    val inviterId: String,
    val inviterName: String,
    val status: String,
    val createdAt: String
)

@Serializable
data class CreateInvitationRequest(
    val friendId: String
)
