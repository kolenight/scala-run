package com.scalarun.backend

import com.scalarun.backend.data.DatabaseFactory
import com.scalarun.backend.data.dao.UserDao
import com.scalarun.backend.data.dao.RunDao
import com.scalarun.backend.data.dao.FriendDao
import com.scalarun.backend.plugins.*
import com.scalarun.backend.repository.AuthRepository
import com.scalarun.backend.websocket.RunSessionManager
import com.scalarun.backend.routes.runRoutes
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*

fun Application.module() {
    DatabaseFactory.init(environment.config)
    
    val userDao = UserDao()
    val runDao = RunDao()
    val friendDao = FriendDao()
    val ghostDao = com.scalarun.backend.data.dao.GhostDao()
    val authRepository = AuthRepository(userDao)
    val sessionManager = RunSessionManager(userDao)
    val emailService = com.scalarun.backend.service.EmailService(environment.config)

    configureSerialization()
    configureSecurity()
    configureSockets()
    configureRouting(authRepository, runDao, sessionManager, emailService, friendDao, userDao, ghostDao)
}
