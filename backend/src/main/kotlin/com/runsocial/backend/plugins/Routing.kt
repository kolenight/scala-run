package com.runsocial.backend.plugins

import com.runsocial.backend.repository.AuthRepository
import com.runsocial.backend.routes.authRoutes
import io.ktor.server.application.*
import com.runsocial.backend.data.dao.RunDao
import com.runsocial.backend.data.dao.UserDao
import com.runsocial.backend.data.dao.FriendDao
import com.runsocial.backend.routes.runRoutes
import com.runsocial.backend.routes.friendRoutes
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.http.content.staticFiles

import com.runsocial.backend.websocket.RunSessionManager
import com.runsocial.backend.routes.socketRoutes
import com.runsocial.backend.routes.meetingRoutes
import com.runsocial.backend.data.dao.MeetingDao
import java.io.File

fun Application.configureRouting(
    authRepository: AuthRepository, 
    runDao: RunDao, 
    sessionManager: RunSessionManager,
    emailService: com.runsocial.backend.service.EmailService,
    friendDao: FriendDao,
    userDao: UserDao
) {
    val meetingDao = MeetingDao()
    val invitationDao = com.runsocial.backend.data.dao.MeetingInvitationDao()
    val uploadsDir = File("uploads").apply { mkdirs() }

    routing {
        get("/") {
            call.respondText("RunSocial Backend API Running")
        }

        staticFiles("/uploads", uploadsDir)
        
        authRoutes(authRepository, emailService)
        runRoutes(runDao)
        socketRoutes(sessionManager)
        meetingRoutes(meetingDao, invitationDao, runDao)
        friendRoutes(friendDao, userDao, runDao)
    }
}
