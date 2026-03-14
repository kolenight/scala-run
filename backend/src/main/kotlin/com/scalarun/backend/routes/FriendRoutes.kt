package com.scalarun.backend.routes

import com.scalarun.backend.data.dao.FriendDao
import com.scalarun.backend.data.dao.UserDao
import com.scalarun.backend.data.dao.RunDao
import com.scalarun.backend.data.models.FriendRequestBody
import com.scalarun.backend.data.models.UserSearchDto
import com.scalarun.backend.data.models.FriendProfileDto
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun Route.friendRoutes(
    friendDao: FriendDao, 
    userDao: UserDao, 
    runDao: RunDao
) {
    authenticate("auth-jwt") {
        route("/api/friends") {

            // GET /api/friends — list of accepted friends
            get {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@get call.respond(HttpStatusCode.Unauthorized)

                val friends = friendDao.getFriends(userId)
                call.respond(friends)
            }

            // GET /api/friends/requests — incoming pending requests
            get("/requests") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@get call.respond(HttpStatusCode.Unauthorized)

                val requests = friendDao.getPendingRequests(userId)
                call.respond(requests)
            }

            // GET /api/friends/search?q=query — search users
            get("/search") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@get call.respond(HttpStatusCode.Unauthorized)

                val query = call.request.queryParameters["q"]
                if (query.isNullOrBlank()) {
                    call.respond(emptyList<UserSearchDto>())
                    return@get
                }

                val users = userDao.searchUsers(query)
                val results = users
                    .filter { it.id != userId } // exclude self
                    .map { user ->
                        val status = friendDao.getFriendshipStatus(userId, user.id)
                        UserSearchDto(
                            id = user.id,
                            username = user.username,
                            email = user.email,
                            friendshipStatus = status,
                            avatarUrl = user.avatarUrl
                        )
                    }
                call.respond(results)
            }

            // GET /api/friends/{id}/profile — get friend's profile and aggregated stats
            get("/{id}/profile") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@get call.respond(HttpStatusCode.Unauthorized)

                val friendId = call.parameters["id"]
                    ?: return@get call.respond(HttpStatusCode.BadRequest)

                // Profile access is now public for any registered user
                /* val status = friendDao.getFriendshipStatus(userId, friendId)
                if (status != "ACCEPTED") {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not friends"))
                    return@get
                } */

                val friendUser = userDao.findUserById(friendId)
                if (friendUser == null) {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "User not found"))
                    return@get
                }

                // Fetch all runs for the friend
                val friendRuns = runDao.getRunsForUser(friendId)
                
                val totalDistanceKm = friendRuns.sumOf { it.distanceMeters } / 1000.0
                val totalRuns = friendRuns.size
                
                // Calculate monthly stats
                val oneMonthAgo = LocalDateTime.now().minusMonths(1)
                val monthDistanceKm = friendRuns
                    .filter { run ->
                        try {
                            val runDate = LocalDateTime.parse(run.startTime, DateTimeFormatter.ISO_DATE_TIME)
                            runDate.isAfter(oneMonthAgo)
                        } catch (e: Exception) {
                            false
                        }
                    }
                    .sumOf { it.distanceMeters } / 1000.0

                // Dynamic achievements logic
                val achievements = mutableSetOf<String>()
                if (totalDistanceKm >= 100.0) achievements.add("HUNDRED_KM_TOTAL")
                if (totalDistanceKm >= 500.0) achievements.add("FIVE_HUNDRED_KM_TOTAL")

                val maxRunDistance = friendRuns.maxOfOrNull { it.distanceMeters } ?: 0.0
                if (maxRunDistance >= 1000.0) achievements.add("FIRST_KM")
                if (maxRunDistance >= 5000.0) achievements.add("FIVE_KM")
                if (maxRunDistance >= 10000.0) achievements.add("TEN_KM")
                if (maxRunDistance >= 21100.0) achievements.add("HALF_MARATHON")
                if (maxRunDistance >= 42200.0) achievements.add("MARATHON")

                val socialRuns = friendRuns.count { it.meetingId != null }
                if (socialRuns >= 1) achievements.add("FIRST_SOCIAL_RUN")

                // Sorting runs by date for streak logic
                val sortedRuns = friendRuns.mapNotNull {
                    try {
                        LocalDateTime.parse(it.startTime, DateTimeFormatter.ISO_DATE_TIME).toLocalDate()
                    } catch (e: Exception) { null }
                }.sortedDescending().distinct()

                var maxStreak = 0
                var currentStreak = 0
                if (sortedRuns.isNotEmpty()) {
                    currentStreak = 1
                    maxStreak = 1
                    for (i in 0 until sortedRuns.size - 1) {
                        if (ChronoUnit.DAYS.between(sortedRuns[i + 1], sortedRuns[i]) == 1L) {
                            currentStreak++
                            if (currentStreak > maxStreak) maxStreak = currentStreak
                        } else {
                            currentStreak = 1
                        }
                    }
                }
                if (maxStreak >= 7) achievements.add("SEVEN_DAY_STREAK")
                if (maxStreak >= 30) achievements.add("THIRTY_DAY_STREAK")

                val profile = FriendProfileDto(
                    userId = friendUser.id,
                    username = friendUser.username,
                    totalDistanceKm = totalDistanceKm,
                    monthDistanceKm = monthDistanceKm,
                    totalRuns = totalRuns,
                    achievements = achievements.toList(),
                    avatarUrl = friendUser.avatarUrl
                )

                call.respond(profile)
            }

            // POST /api/friends/request — send friend request
            post("/request") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@post call.respond(HttpStatusCode.Unauthorized)

                val body = call.receive<FriendRequestBody>()

                if (userId == body.targetUserId) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Cannot add yourself"))
                    return@post
                }

                val success = friendDao.sendRequest(userId, body.targetUserId)
                if (success) {
                    call.respond(HttpStatusCode.Created, mapOf("message" to "Request sent"))
                } else {
                    call.respond(HttpStatusCode.Conflict, mapOf("error" to "Request already exists"))
                }
            }

            // POST /api/friends/{id}/accept — accept a friend request
            post("/{id}/accept") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@post call.respond(HttpStatusCode.Unauthorized)

                val requesterId = call.parameters["id"]
                    ?: return@post call.respond(HttpStatusCode.BadRequest)

                val success = friendDao.acceptRequest(userId, requesterId)
                if (success) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Friend request accepted"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Request not found"))
                }
            }

            // POST /api/friends/{id}/decline — decline a friend request
            post("/{id}/decline") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@post call.respond(HttpStatusCode.Unauthorized)

                val requesterId = call.parameters["id"]
                    ?: return@post call.respond(HttpStatusCode.BadRequest)

                val success = friendDao.declineRequest(userId, requesterId)
                if (success) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Friend request declined"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Request not found"))
                }
            }

            // DELETE /api/friends/{id} — remove a friend
            delete("/{id}") {
                val userId = call.principal<JWTPrincipal>()
                    ?.payload?.getClaim("userId")?.asString()
                    ?: return@delete call.respond(HttpStatusCode.Unauthorized)

                val friendUserId = call.parameters["id"]
                    ?: return@delete call.respond(HttpStatusCode.BadRequest)

                val success = friendDao.removeFriend(userId, friendUserId)
                if (success) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Friend removed"))
                } else {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Friend not found"))
                }
            }
        }
    }
}
