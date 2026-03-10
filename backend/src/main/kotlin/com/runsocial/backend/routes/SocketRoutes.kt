package com.runsocial.backend.routes

import com.runsocial.backend.websocket.RunSessionManager
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.channels.consumeEach
import java.util.*

fun Route.socketRoutes(sessionManager: RunSessionManager) {
    authenticate("auth-jwt") {
        webSocket("/ws/run-session/{meetingId}") {
            val meetingId = call.parameters["meetingId"]
            if (meetingId == null) {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Missing meetingId"))
                return@webSocket
            }
            
            // Extract user ID from JWT principal
            val principal = call.principal<JWTPrincipal>()
            val userId = principal?.payload?.getClaim("userId")?.asString()
            
            if (userId == null) {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Unauthorized"))
                return@webSocket
            }

            try {
                sessionManager.join(meetingId, userId, this)
                
                // Keep connection open and handle incoming location updates
                incoming.consumeEach { frame ->
                    if (frame is Frame.Text) {
                        val messageVal = frame.readText()
                        // Обновляем состояние участника и рассылаем новый список
                        sessionManager.handleLocationUpdate(meetingId, userId, messageVal)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                sessionManager.leave(meetingId, this)
            }
        }
    }
}
