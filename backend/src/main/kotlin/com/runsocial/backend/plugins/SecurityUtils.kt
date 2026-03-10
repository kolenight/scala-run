package com.runsocial.backend.plugins

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

fun ApplicationCall.getUserId(): String? {
    val principal = principal<JWTPrincipal>()
    return principal?.payload?.getClaim("userId")?.asString()
}
