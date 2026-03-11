package com.scalarun.backend.plugins

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

fun Application.configureSecurity() {
    // TODO: Configure JWT Authentication
    authentication {
        jwt("auth-jwt") {
            realm = "ScalaRun Backend"
            verifier(
                com.auth0.jwt.JWT
                    .require(com.auth0.jwt.algorithms.Algorithm.HMAC256("secret-key-that-should-be-changed-in-production"))
                    .withAudience("scalarun-users")
                    .withIssuer("https://scalarun.app/")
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
