package com.fretpro.server

import com.fretpro.shared.AcceptInvitationRequest
import com.fretpro.shared.AdminProjectSummaryDto
import com.fretpro.shared.AdminUserDto
import com.fretpro.shared.ApiError
import com.fretpro.shared.AuthSessionDto
import com.fretpro.shared.CreateInvitationRequest
import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.RegisterRequest
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SetSystemRoleRequest
import com.fretpro.shared.SongProjectDto
import com.fretpro.shared.SongSectionDto
import com.fretpro.shared.SystemRole
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ApplicationTest {
    private val clock = Clock.fixed(Instant.parse("2026-07-25T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun privateProjectsCanBeInvitedEditedAndConflictSafely() = testApplication {
        val store = InMemoryStore()
        application { module(store, SecurityService(clock)) }
        val client = jsonClient()

        val alice = client.register("alice@example.com", "Alice")
        val bob = client.register("bob@example.com", "Bob")
        val project = client.post("/v1/projects") {
            bearerAuth(alice.token)
            jsonBody(
                CreateSongProjectRequest(
                    title = "Band practice",
                    sections = listOf(
                        SongSectionDto(
                            order = 0,
                            label = "Verse",
                            root = "E",
                            scaleType = "MINOR_PENTATONIC",
                        ),
                    ),
                ),
            )
        }.body<SongProjectDto>()

        val privateResponse = client.get("/v1/projects/${project.id}") {
            bearerAuth(bob.token)
        }
        assertEquals(HttpStatusCode.NotFound, privateResponse.status)

        val invitation = client.post("/v1/projects/${project.id}/invitations") {
            bearerAuth(alice.token)
            jsonBody(CreateInvitationRequest("bob@example.com", ProjectRole.EDITOR))
        }.body<com.fretpro.shared.InvitationDto>()
        val inviteToken = assertNotNull(invitation.inviteToken)

        val accepted = client.post("/v1/invitations/accept") {
            bearerAuth(bob.token)
            jsonBody(AcceptInvitationRequest(inviteToken))
        }.body<SongProjectDto>()
        assertEquals(ProjectRole.EDITOR, accepted.role)

        val updated = client.put("/v1/projects/${project.id}") {
            bearerAuth(bob.token)
            jsonBody(
                SaveSongProjectRequest(
                    title = "Band practice",
                    expectedRevision = 1,
                    sections = project.sections + SongSectionDto(
                        order = 1,
                        label = "Chorus",
                        root = "G",
                        scaleType = "MAJOR",
                        notes = "Repeat twice",
                    ),
                ),
            )
        }.body<SongProjectDto>()
        assertEquals(2, updated.revision)
        assertEquals(2, updated.sections.size)

        val staleSave = client.put("/v1/projects/${project.id}") {
            bearerAuth(alice.token)
            jsonBody(
                SaveSongProjectRequest(
                    title = "Stale title",
                    expectedRevision = 1,
                    sections = project.sections,
                ),
            )
        }
        assertEquals(HttpStatusCode.Conflict, staleSave.status)
        assertEquals("revision_conflict", staleSave.body<ApiError>().code)
    }

    @Test
    fun unauthenticatedProjectAccessIsRejected() = testApplication {
        application { module(InMemoryStore(), SecurityService(clock)) }
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/projects").status)
    }

    @Test
    fun globalAdminRoleIsEnforcedWithoutBypassingProjectPrivacy() = testApplication {
        val store = InMemoryStore()
        application { module(store, SecurityService(clock)) }
        val client = jsonClient()
        val owner = client.register("owner@example.com", "Owner")
        val admin = client.register("admin@example.com", "Admin")
        store.promoteForTest(admin.user.id)
        val project = client.post("/v1/projects") {
            bearerAuth(owner.token)
            jsonBody(CreateSongProjectRequest("Private arrangement"))
        }.body<SongProjectDto>()

        assertEquals(
            HttpStatusCode.Forbidden,
            client.get("/v1/admin/users") { bearerAuth(owner.token) }.status,
        )
        assertEquals(
            HttpStatusCode.NotFound,
            client.get("/v1/projects/${project.id}") { bearerAuth(admin.token) }.status,
        )

        val users = client.get("/v1/admin/users") {
            bearerAuth(admin.token)
        }.body<List<AdminUserDto>>()
        assertEquals(2, users.size)

        val projects = client.get("/v1/admin/projects") {
            bearerAuth(admin.token)
        }.body<List<AdminProjectSummaryDto>>()
        assertEquals(listOf(project.id), projects.map { it.id })

        val promotedOwner = client.patch("/v1/admin/users/${owner.user.id}/role") {
            bearerAuth(admin.token)
            jsonBody(SetSystemRoleRequest(SystemRole.ADMIN))
        }.body<com.fretpro.shared.UserDto>()
        assertEquals(SystemRole.ADMIN, promotedOwner.systemRole)
    }

    private fun ApplicationTestBuilder.jsonClient(): HttpClient =
        createClient {
            install(ContentNegotiation) {
                json(Json { explicitNulls = false })
            }
        }

    private suspend fun HttpClient.register(email: String, name: String): AuthSessionDto =
        post("/v1/auth/register") {
            jsonBody(RegisterRequest(email, "correct-horse-battery-staple", name))
        }.body()

    private inline fun <reified T> io.ktor.client.request.HttpRequestBuilder.jsonBody(body: T) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }
}
