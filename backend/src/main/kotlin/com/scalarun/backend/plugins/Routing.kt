package com.scalarun.backend.plugins

import com.scalarun.backend.repository.AuthRepository
import com.scalarun.backend.routes.authRoutes
import io.ktor.server.application.*
import com.scalarun.backend.data.dao.RunDao
import com.scalarun.backend.data.dao.UserDao
import com.scalarun.backend.data.dao.FriendDao
import com.scalarun.backend.routes.runRoutes
import com.scalarun.backend.routes.friendRoutes
import com.scalarun.backend.routes.ghostRoutes
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.http.content.staticFiles

import com.scalarun.backend.websocket.RunSessionManager
import com.scalarun.backend.routes.socketRoutes
import com.scalarun.backend.routes.meetingRoutes
import com.scalarun.backend.data.dao.MeetingDao
import java.io.File

fun Application.configureRouting(
    authRepository: AuthRepository, 
    runDao: RunDao, 
    sessionManager: RunSessionManager,
    emailService: com.scalarun.backend.service.EmailService,
    friendDao: FriendDao,
    userDao: UserDao,
    ghostDao: com.scalarun.backend.data.dao.GhostDao
) {
    val meetingDao = MeetingDao()
    val invitationDao = com.scalarun.backend.data.dao.MeetingInvitationDao()
    val uploadsDir = File("uploads").apply { mkdirs() }

    routing {
        get("/") {
            call.respondText("ScalaRun Backend API Running")
        }

        staticFiles("/uploads", uploadsDir)
        
        authRoutes(authRepository, emailService)
        runRoutes(runDao)
        socketRoutes(sessionManager)
        meetingRoutes(meetingDao, invitationDao, runDao)
        friendRoutes(friendDao, userDao, runDao)
        ghostRoutes(ghostDao)
    }
}
