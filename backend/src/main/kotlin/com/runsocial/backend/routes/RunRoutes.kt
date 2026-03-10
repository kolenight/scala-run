package com.runsocial.backend.routes

import com.runsocial.backend.data.dao.RunDao
import com.runsocial.backend.data.models.CreateRunRequest
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.runRoutes(runDao: RunDao) {
    authenticate("auth-jwt") {
        route("/api/runs") {
            post {
                val principal = call.principal<JWTPrincipal>()
                val userId = principal?.payload?.getClaim("userId")?.asString()
                
                if (userId == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                    return@post
                }
                
                try {
                    val request = call.receive<CreateRunRequest>()
                    val createdRun = runDao.createRun(userId, request)
                    
                    if (createdRun != null) {
                        call.respond(HttpStatusCode.Created, createdRun)
                    } else {
                        call.respond(HttpStatusCode.InternalServerError, "Failed to save run")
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
                
                val runs = runDao.getRunsForUser(userId)
                call.respond(runs)
            }
            
            get("/{id}") {
                val runId = call.parameters["id"]
                if (runId == null) {
                    call.respond(HttpStatusCode.BadRequest, "Missing run ID")
                    return@get
                }
                
                val run = runDao.getRunById(runId)
                if (run != null) {
                    call.respond(run)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}
