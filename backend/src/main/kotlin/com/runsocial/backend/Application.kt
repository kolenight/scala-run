package com.runsocial.backend

import com.runsocial.backend.data.DatabaseFactory
import com.runsocial.backend.data.dao.UserDao
import com.runsocial.backend.data.dao.RunDao
import com.runsocial.backend.data.dao.FriendDao
import com.runsocial.backend.plugins.*
import com.runsocial.backend.repository.AuthRepository
import com.runsocial.backend.websocket.RunSessionManager
import com.runsocial.backend.routes.runRoutes
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*

fun Application.module() {
    DatabaseFactory.init(environment.config)
    
    val userDao = UserDao()
    val runDao = RunDao()
    val friendDao = FriendDao()
    val authRepository = AuthRepository(userDao)
    val sessionManager = RunSessionManager(userDao)
    val emailService = com.runsocial.backend.service.EmailService(environment.config)

    configureSerialization()
    configureSecurity()
    configureSockets()
    configureRouting(authRepository, runDao, sessionManager, emailService, friendDao, userDao)
}
