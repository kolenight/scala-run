package com.runsocial.backend.data.dao

import com.runsocial.backend.data.DatabaseFactory.dbQuery
import com.runsocial.backend.data.models.*
import org.jetbrains.exposed.sql.*
import java.util.*

class MeetingInvitationDao {

    suspend fun createInvitation(meetingId: UUID, inviterId: UUID, inviteeId: UUID): Boolean = dbQuery {
        // Check if already invited
        val existing = MeetingInvitations.select {
            (MeetingInvitations.meetingId eq meetingId) and
            (MeetingInvitations.inviteeId eq inviteeId)
        }.singleOrNull()

        if (existing != null) return@dbQuery false

        MeetingInvitations.insert {
            it[MeetingInvitations.id] = UUID.randomUUID()
            it[MeetingInvitations.meetingId] = meetingId
            it[MeetingInvitations.inviterId] = inviterId
            it[MeetingInvitations.inviteeId] = inviteeId
            it[MeetingInvitations.status] = "PENDING"
        }
        true
    }

    suspend fun getInvitationsForUser(userId: UUID): List<MeetingInvitationDto> = dbQuery {
        MeetingInvitations
            .join(Meetings, JoinType.INNER, additionalConstraint = { MeetingInvitations.meetingId eq Meetings.id })
            .join(Users, JoinType.INNER, additionalConstraint = { MeetingInvitations.inviterId eq Users.id })
            .slice(MeetingInvitations.id, MeetingInvitations.meetingId, Meetings.title, 
                   MeetingInvitations.inviterId, Users.username, MeetingInvitations.status, MeetingInvitations.createdAt)
            .select {
                (MeetingInvitations.inviteeId eq userId) and
                (MeetingInvitations.status eq "PENDING")
            }
            .map { row ->
                MeetingInvitationDto(
                    id = row[MeetingInvitations.id].toString(),
                    meetingId = row[MeetingInvitations.meetingId].toString(),
                    meetingTitle = row[Meetings.title],
                    inviterId = row[MeetingInvitations.inviterId].toString(),
                    inviterName = row[Users.username],
                    status = row[MeetingInvitations.status],
                    createdAt = row[MeetingInvitations.createdAt].toString()
                )
            }
    }

    suspend fun respondToInvitation(invitationId: UUID, userId: UUID, accept: Boolean): Boolean = dbQuery {
        val status = if (accept) "ACCEPTED" else "DECLINED"
        
        // Use SqlExpressionBuilder.eq explicitly if needed, but here simple DSL should work
        val updated = MeetingInvitations.update({ (MeetingInvitations.id eq invitationId) and (MeetingInvitations.inviteeId eq userId) }) {
            it[MeetingInvitations.status] = status
        } > 0

        if (updated && accept) {
            // Add to meeting participants
            val invitation = MeetingInvitations.select { MeetingInvitations.id eq invitationId }.single()
            val meetingId = invitation[MeetingInvitations.meetingId]
            
            Participants.insert {
                it[Participants.meetingId] = meetingId
                it[Participants.userId] = userId
                it[Participants.joinedAt] = java.time.LocalDateTime.now()
            }
        }
        updated
    }
}
