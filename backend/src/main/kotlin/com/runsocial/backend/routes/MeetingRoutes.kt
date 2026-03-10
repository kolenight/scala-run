package com.runsocial.backend.routes

import com.runsocial.backend.data.dao.MeetingDao
import com.runsocial.backend.data.models.CreateMeetingRequest
import com.runsocial.backend.plugins.getUserId
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.time.LocalDateTime
import java.util.*

import com.runsocial.backend.data.dao.RunDao

fun Route.meetingRoutes(
    meetingDao: MeetingDao, 
    invitationDao: com.runsocial.backend.data.dao.MeetingInvitationDao,
    runDao: RunDao
) {
    authenticate("auth-jwt") {
        route("/api/meetings") {
            get {
                val lat = call.parameters["lat"]?.toDoubleOrNull() ?: 0.0
                val lon = call.parameters["lon"]?.toDoubleOrNull() ?: 0.0
                val radius = call.parameters["radius"]?.toDoubleOrNull() ?: 10.0
                
                val meetings = meetingDao.listMeetings(lat, lon, radius)
                call.respond(meetings)
            }
            
            get("/invites") {
                val userIdString = call.getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)
                val userId = UUID.fromString(userIdString)
                val invites = invitationDao.getInvitationsForUser(userId)
                call.respond(invites)
            }

            get("/participating") {
                val userIdString = call.getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)
                val userId = UUID.fromString(userIdString)
                val meetings = meetingDao.getParticipatingMeetings(userId)
                call.respond(meetings)
            }

            post {
                val userIdString = call.getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                val userId = UUID.fromString(userIdString)
                
                try {
                    val request = call.receive<CreateMeetingRequest>()
                    
                    val meeting = meetingDao.createMeeting(
                        creatorId = userId,
                        title = request.title,
                        description = request.description,
                        lat = request.startLatitude,
                        lon = request.startLongitude,
                        scheduledTime = LocalDateTime.parse(request.scheduledTime),
                        maxParticipants = request.maxParticipants,
                        distanceKm = request.distanceKm
                    )
                    
                    if (meeting != null) {
                        call.respond(HttpStatusCode.Created, meeting)
                    } else {
                        call.respond(HttpStatusCode.InternalServerError, "Failed to create meeting")
                    }
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid date or data: ${e.message}")
                }
            }

            route("/invites/{id}") {
                 post("/respond") {
                     val userIdString = call.getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                     val userId = UUID.fromString(userIdString)
                     val inviteId = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@post call.respond(HttpStatusCode.BadRequest)
                     val accept = call.request.queryParameters["accept"]?.toBoolean() ?: false
                     
                     if (invitationDao.respondToInvitation(inviteId, userId, accept)) {
                         call.respond(HttpStatusCode.OK)
                     } else {
                         call.respond(HttpStatusCode.BadRequest, "Failed to respond or invitation not found")
                     }
                 }
            }

            route("/{id}") {
                get {
                    val id = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@get call.respond(HttpStatusCode.BadRequest)
                    val meeting = meetingDao.getMeeting(id)
                    if (meeting != null) {
                        call.respond(meeting)
                    } else {
                        call.respond(HttpStatusCode.NotFound)
                    }
                }

                get("/results") {
                    val id = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest)
                    val runs = runDao.getRunsForMeeting(id)
                    call.respond(runs)
                }

                post("/invite") {
                    val userIdString = call.getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                    val userId = UUID.fromString(userIdString)
                    val meetingId = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@post call.respond(HttpStatusCode.BadRequest)
                    val request = call.receive<com.runsocial.backend.data.models.CreateInvitationRequest>()
                    val friendId = UUID.fromString(request.friendId)
                    
                    if (invitationDao.createInvitation(meetingId, userId, friendId)) {
                        call.respond(HttpStatusCode.OK)
                    } else {
                        call.respond(HttpStatusCode.Conflict, "Already invited or error")
                    }
                }

                post("/join") {
                    val userIdString = call.getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                    val userId = UUID.fromString(userIdString)
                    val meetingId = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@post call.respond(HttpStatusCode.BadRequest)
                    
                    if (meetingDao.joinMeeting(meetingId, userId)) {
                        call.respond(HttpStatusCode.OK)
                    } else {
                        call.respond(HttpStatusCode.InternalServerError)
                    }
                }

                post("/leave") {
                    val userIdString = call.getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                    val userId = UUID.fromString(userIdString)
                    val meetingId = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@post call.respond(HttpStatusCode.BadRequest)
                    
                    if (meetingDao.leaveMeeting(meetingId, userId)) {
                        call.respond(HttpStatusCode.OK)
                    } else {
                        call.respond(HttpStatusCode.InternalServerError)
                    }
                }
                
                post("/start") { call.respond(HttpStatusCode.OK) }
                post("/end") {
                    val meetingId = call.parameters["id"]?.let { UUID.fromString(it) } ?: return@post call.respond(HttpStatusCode.BadRequest)
                    if (meetingDao.endMeeting(meetingId)) {
                        call.respond(HttpStatusCode.OK)
                    } else {
                        call.respond(HttpStatusCode.NotFound)
                    }
                }
            }
        }
    }
}
