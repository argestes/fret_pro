package com.fretpro.server

import com.fretpro.server.persistence.DatabaseConfig
import com.fretpro.server.persistence.JdbcStore
import com.fretpro.shared.ApiError
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.bearer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.slf4j.event.Level

fun main() {
    val config = DatabaseConfig.fromEnvironment()
    val store = JdbcStore.connect(config)
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module(store)
    }.start(wait = true)
}

fun Application.module(
    store: Store,
    security: SecurityService = SecurityService(),
) {
    val appLog = environment.log
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = false
            explicitNulls = false
        })
    }
    install(CallLogging) {
        level = Level.INFO
        filter { !it.request.path().endsWith("/health") }
    }
    install(StatusPages) {
        exception<ContentTransformationException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                ApiError("invalid_json", "The request body is missing or invalid."),
            )
        }
        exception<ApiException> { call, cause ->
            call.respond(cause.status, cause.error)
        }
        exception<Throwable> { call, cause ->
            appLog.error("Unhandled request failure", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiError("internal_error", "The server could not complete the request."),
            )
        }
    }
    install(Authentication) {
        bearer("session") {
            realm = "fretpro"
            authenticate { credentials ->
                store.findUserBySession(
                    tokenHash = security.hashToken(credentials.token),
                    now = security.now(),
                )?.let { UserPrincipal(it.id, it.email, it.displayName, it.systemRole) }
            }
        }
    }
    routing {
        get("/health") {
            call.respond(mapOf("status" to "ok"))
        }
        apiRoutes(store, security)
    }
}
