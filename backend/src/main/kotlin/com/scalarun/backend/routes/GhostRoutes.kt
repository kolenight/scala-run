package com.scalarun.backend.routes

import com.scalarun.backend.data.dao.GhostDao
import com.scalarun.backend.data.models.CreateGhostTrackRequest
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.ghostRoutes(ghostDao: GhostDao) {
    authenticate("auth-jwt") {
        route("/api/ghosts") {
            post {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()

                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }

                try {
                    val request = call.receive<CreateGhostTrackRequest>()
                    val created = ghostDao.createGhostTrack(userId, request)

                    if (created != null) {
                        call.respond(HttpStatusCode.Created, created)
                    } else {
                        call.respond(HttpStatusCode.InternalServerError, "Failed to save ghost track")
                    }
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid data: ${e.message}")
                }
            }

            get {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()

                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@get
                }

                val ghosts = ghostDao.getGhostTracksForUser(userId)
                call.respond(ghosts)
            }
        }
    }
}
