package com.scalarun.backend.data.dao

import com.scalarun.backend.data.DatabaseFactory.dbQuery
import com.scalarun.backend.data.models.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.util.*

class FriendDao {

    /**
     * Send a friend request from userId to targetUserId.
     * Returns true if the request was created.
     */
    suspend fun sendRequest(userId: String, targetUserId: String): Boolean = dbQuery {
        val userUuid = UUID.fromString(userId)
        val targetUuid = UUID.fromString(targetUserId)

        // Check if relationship already exists (in either direction)
        val existing = Friendships.selectAll()
            .where {
                ((Friendships.userId eq userUuid) and (Friendships.friendId eq targetUuid)) or
                ((Friendships.userId eq targetUuid) and (Friendships.friendId eq userUuid))
            }
            .singleOrNull()

        if (existing != null) {
            val existingStatus = existing[Friendships.status]
            val existingRequester = existing[Friendships.userId]
            val existingReceiver = existing[Friendships.friendId]

            if (
                existingStatus == "PENDING" &&
                existingRequester == targetUuid &&
                existingReceiver == userUuid
            ) {
                return@dbQuery Friendships.update({
                    (Friendships.userId eq targetUuid) and
                        (Friendships.friendId eq userUuid) and
                        (Friendships.status eq "PENDING")
                }) {
                    it[status] = "ACCEPTED"
                } > 0
            }

            return@dbQuery false
        }

        Friendships.insert {
            it[Friendships.userId] = userUuid
            it[Friendships.friendId] = targetUuid
            it[status] = "PENDING"
        }
        true
    }

    /**
     * Accept a friend request. The accepter is the friendId in the original request.
     */
    suspend fun acceptRequest(currentUserId: String, requesterId: String): Boolean = dbQuery {
        val currentUuid = UUID.fromString(currentUserId)
        val requesterUuid = UUID.fromString(requesterId)

        Friendships.update({
            (Friendships.userId eq requesterUuid) and
            (Friendships.friendId eq currentUuid) and
            (Friendships.status eq "PENDING")
        }) {
            it[status] = "ACCEPTED"
        } > 0
    }

    /**
     * Decline a friend request.
     */
    suspend fun declineRequest(currentUserId: String, requesterId: String): Boolean = dbQuery {
        val currentUuid = UUID.fromString(currentUserId)
        val requesterUuid = UUID.fromString(requesterId)

        Friendships.deleteWhere {
            (Friendships.userId eq requesterUuid) and
            (Friendships.friendId eq currentUuid) and
            (Friendships.status eq "PENDING")
        } > 0
    }

    /**
     * Remove a friend (accepted friendship, in either direction).
     */
    suspend fun removeFriend(currentUserId: String, friendUserId: String): Boolean = dbQuery {
        val currentUuid = UUID.fromString(currentUserId)
        val friendUuid = UUID.fromString(friendUserId)

        Friendships.deleteWhere {
            ((Friendships.userId eq currentUuid) and (Friendships.friendId eq friendUuid)) or
            ((Friendships.userId eq friendUuid) and (Friendships.friendId eq currentUuid))
        } > 0
    }

    /**
     * Get list of accepted friends for a user.
     */
    suspend fun getFriends(userId: String): List<FriendDto> = dbQuery {
        val userUuid = UUID.fromString(userId)

        // Friends where user sent request
        val sentFriends = Friendships
            .innerJoin(Users, { friendId }, { Users.id })
            .selectAll()
            .where {
                (Friendships.userId eq userUuid) and (Friendships.status eq "ACCEPTED")
            }
            .map { row ->
                FriendDto(
                    id = row[Users.id].toString(),
                    username = row[Users.username],
                    email = row[Users.email],
                    status = "ACCEPTED",
                    avatarUrl = row[Users.avatarUrl]
                )
            }

        // Friends where user received request
        val receivedFriends = Friendships
            .innerJoin(Users, { Friendships.userId }, { Users.id })
            .selectAll()
            .where {
                (Friendships.friendId eq userUuid) and (Friendships.status eq "ACCEPTED")
            }
            .map { row ->
                FriendDto(
                    id = row[Users.id].toString(),
                    username = row[Users.username],
                    email = row[Users.email],
                    status = "ACCEPTED",
                    avatarUrl = row[Users.avatarUrl]
                )
            }

        sentFriends + receivedFriends
    }

    /**
     * Get incoming friend requests (pending) for a user.
     */
    suspend fun getPendingRequests(userId: String): List<FriendRequestDto> = dbQuery {
        val userUuid = UUID.fromString(userId)

        Friendships
            .innerJoin(Users, { Friendships.userId }, { Users.id })
            .selectAll()
            .where {
                (Friendships.friendId eq userUuid) and (Friendships.status eq "PENDING")
            }
            .map { row ->
                FriendRequestDto(
                    fromUserId = row[Users.id].toString(),
                    fromUserName = row[Users.username],
                    fromUserEmail = row[Users.email],
                    createdAt = row[Friendships.createdAt].toString(),
                    avatarUrl = row[Users.avatarUrl]
                )
            }
    }

    /**
     * Get friendship status between two users (for search results).
     */
    suspend fun getFriendshipStatus(userId: String, otherUserId: String): String? = dbQuery {
        val userUuid = UUID.fromString(userId)
        val otherUuid = UUID.fromString(otherUserId)

        val relation = Friendships.selectAll()
            .where {
                ((Friendships.userId eq userUuid) and (Friendships.friendId eq otherUuid)) or
                ((Friendships.userId eq otherUuid) and (Friendships.friendId eq userUuid))
            }
            .singleOrNull()
            ?: return@dbQuery null

        when {
            relation[Friendships.status] == "ACCEPTED" -> "ACCEPTED"
            relation[Friendships.status] == "PENDING" &&
                relation[Friendships.userId] == userUuid &&
                relation[Friendships.friendId] == otherUuid -> "PENDING"
            relation[Friendships.status] == "PENDING" &&
                relation[Friendships.userId] == otherUuid &&
                relation[Friendships.friendId] == userUuid -> "INCOMING_PENDING"
            else -> null
        }
    }
}
