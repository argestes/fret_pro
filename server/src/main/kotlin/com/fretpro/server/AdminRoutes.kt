package com.fretpro.server

import com.fretpro.shared.SetSystemRoleRequest
import com.fretpro.shared.SystemRole
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.route

fun Route.adminRoutes(store: Store) {
    route("/admin") {
        get("/users") {
            val admin = call.requireAdmin()
            call.respond(store.listAdminUsers(admin.id))
        }

        get("/projects") {
            val admin = call.requireAdmin()
            call.respond(store.listAdminProjects(admin.id))
        }

        patch("/users/{userId}/role") {
            val admin = call.requireAdmin()
            val userId = call.parameters["userId"]?.takeIf(String::isNotBlank)
                ?: throw BadRequestException("invalid_user_id", "User ID is required.")
            val request = call.receive<SetSystemRoleRequest>()
            call.respond(store.setSystemRole(admin.id, userId, request.role))
        }
    }
}

private fun ApplicationCall.requireAdmin(): UserPrincipal {
    val principal = principal<UserPrincipal>() ?: throw UnauthorizedException()
    if (principal.systemRole != SystemRole.ADMIN) {
        throw ForbiddenException("Administrator access is required.")
    }
    return principal
}
