package com.runsocial.backend.plugins

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

fun Application.configureSecurity() {
    // TODO: Configure JWT Authentication
    authentication {
        jwt("auth-jwt") {
            realm = "RunSocial Backend"
            verifier(
                com.auth0.jwt.JWT
                    .require(com.auth0.jwt.algorithms.Algorithm.HMAC256("secret-key-that-should-be-changed-in-production"))
                    .withAudience("runsocial-users")
                    .withIssuer("https://runsocial.app/")
                    .build()
            )
            validate { credential ->
                if (credential.payload.getClaim("userId").asString() != "") {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
        }
    }
}
