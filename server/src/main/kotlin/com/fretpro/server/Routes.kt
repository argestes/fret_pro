package com.fretpro.server

import com.fretpro.shared.AcceptInvitationRequest
import com.fretpro.shared.AuthRequest
import com.fretpro.shared.AuthSessionDto
import com.fretpro.shared.CreateInvitationRequest
import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.RegisterRequest
import com.fretpro.shared.SaveSongProjectRequest
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.apiRoutes(store: Store, security: SecurityService) {
    route("/v1") {
        route("/auth") {
            post("/register") {
                val request = call.receive<RegisterRequest>()
                validateRegistration(request.email, request.password, request.displayName)
                val passwordHash = security.hashPassword(request.password)
                val record = store.createUser(
                    email = request.email.trim().lowercase(),
                    displayName = request.displayName.trim(),
                    passwordHash = passwordHash,
                )
                call.respond(HttpStatusCode.Created, createSession(store, security, record.user))
            }

            post("/login") {
                val request = call.receive<AuthRequest>()
                if (request.password.length > 200 || request.email.length > 254) {
                    throw UnauthorizedException("Email or password is incorrect.")
                }
                val record = store.findUserByEmail(request.email.trim().lowercase())
                if (record == null || !security.verifyPassword(request.password, record.passwordHash)) {
                    throw UnauthorizedException("Email or password is incorrect.")
                }
                call.respond(createSession(store, security, record.user))
            }
        }

        authenticate("session") {
            post("/auth/logout") {
                val token = call.request.headers["Authorization"]
                    ?.removePrefix("Bearer ")
                    ?: throw UnauthorizedException()
                store.deleteSession(security.hashToken(token))
                call.respond(HttpStatusCode.NoContent)
            }

            route("/projects") {
                get {
                    val user = call.requireUser()
                    call.respond(store.listProjects(user.id))
                }

                post {
                    val user = call.requireUser()
                    val request = call.receive<CreateSongProjectRequest>()
                    validateProject(request)
                    call.respond(
                        HttpStatusCode.Created,
                        store.createProject(user.id, request, security.now()),
                    )
                }

                get("/{projectId}") {
                    val user = call.requireUser()
                    call.respond(store.getProject(user.id, call.projectId()))
                }

                put("/{projectId}") {
                    val user = call.requireUser()
                    val request = call.receive<SaveSongProjectRequest>()
                    if (request.expectedRevision < 1) {
                        throw BadRequestException("invalid_revision", "Expected revision must be positive.")
                    }
                    validateProject(request)
                    call.respond(
                        store.saveProject(user.id, call.projectId(), request, security.now()),
                    )
                }

                delete("/{projectId}") {
                    val user = call.requireUser()
                    store.deleteProject(user.id, call.projectId(), security.now())
                    call.respond(HttpStatusCode.NoContent)
                }

                delete("/{projectId}/members/{memberId}") {
                    val user = call.requireUser()
                    val memberId = call.parameters["memberId"]?.takeIf(String::isNotBlank)
                        ?: throw BadRequestException("invalid_user_id", "Member ID is required.")
                    store.removeMember(user.id, call.projectId(), memberId)
                    call.respond(HttpStatusCode.NoContent)
                }

                post("/{projectId}/invitations") {
                    val user = call.requireUser()
                    val request = call.receive<CreateInvitationRequest>()
                    if (!request.email.contains('@') || request.email.length > 254) {
                        throw BadRequestException("invalid_email", "Enter a valid invitation email.")
                    }
                    if (request.role == ProjectRole.OWNER) {
                        throw BadRequestException("invalid_role", "Invitations can grant editor or viewer access.")
                    }
                    val rawToken = security.newToken()
                    call.respond(
                        HttpStatusCode.Created,
                        store.createInvitation(
                            userId = user.id,
                            projectId = call.projectId(),
                            email = request.email.trim().lowercase(),
                            role = request.role,
                            tokenHash = security.hashToken(rawToken),
                            expiresAt = security.invitationExpiry(),
                            now = security.now(),
                            rawToken = rawToken,
                        ),
                    )
                }
            }

            post("/invitations/accept") {
                val user = call.requireUser()
                val request = call.receive<AcceptInvitationRequest>()
                if (request.token.isBlank()) {
                    throw BadRequestException("invalid_invitation", "Invitation token is required.")
                }
                call.respond(
                    store.acceptInvitation(
                        userId = user.id,
                        tokenHash = security.hashToken(request.token),
                        now = security.now(),
                    ),
                )
            }

            adminRoutes(store)
        }
    }
}

private fun createSession(
    store: Store,
    security: SecurityService,
    user: com.fretpro.shared.UserDto,
): AuthSessionDto {
    val token = security.newToken()
    val expiresAt = security.sessionExpiry()
    store.createSession(user.id, security.hashToken(token), expiresAt)
    return AuthSessionDto(
        token = token,
        expiresAt = expiresAt.toString(),
        user = user,
    )
}

private fun io.ktor.server.application.ApplicationCall.requireUser(): UserPrincipal =
    principal<UserPrincipal>() ?: throw UnauthorizedException()

private fun io.ktor.server.application.ApplicationCall.projectId(): String =
    parameters["projectId"]?.takeIf(String::isNotBlank)
        ?: throw BadRequestException("invalid_project_id", "Project ID is required.")
