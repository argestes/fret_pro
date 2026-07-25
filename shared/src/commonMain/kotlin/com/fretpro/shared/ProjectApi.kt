package com.fretpro.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

interface ProjectApi {
    suspend fun register(request: RegisterRequest): AuthSessionDto
    suspend fun login(request: AuthRequest): AuthSessionDto
    suspend fun listProjects(token: String): List<SongProjectDto>
    suspend fun createProject(token: String, request: CreateSongProjectRequest): SongProjectDto
    suspend fun getProject(token: String, projectId: String): SongProjectDto
    suspend fun saveProject(token: String, projectId: String, request: SaveSongProjectRequest): SongProjectDto
    suspend fun deleteProject(token: String, projectId: String)
    suspend fun removeMember(token: String, projectId: String, userId: String)
    suspend fun invite(token: String, projectId: String, request: CreateInvitationRequest): InvitationDto
    suspend fun acceptInvitation(token: String, request: AcceptInvitationRequest): SongProjectDto
}

class KtorProjectApi(
    baseUrl: String,
    private val client: HttpClient = defaultProjectHttpClient(),
) : ProjectApi {
    private val apiRoot = baseUrl.trimEnd('/') + "/v1"

    override suspend fun register(request: RegisterRequest): AuthSessionDto =
        client.post("$apiRoot/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    override suspend fun login(request: AuthRequest): AuthSessionDto =
        client.post("$apiRoot/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    override suspend fun listProjects(token: String): List<SongProjectDto> =
        client.get("$apiRoot/projects") { bearerAuth(token) }.body()

    override suspend fun createProject(
        token: String,
        request: CreateSongProjectRequest,
    ): SongProjectDto = client.post("$apiRoot/projects") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

    override suspend fun getProject(token: String, projectId: String): SongProjectDto =
        client.get("$apiRoot/projects/$projectId") { bearerAuth(token) }.body()

    override suspend fun saveProject(
        token: String,
        projectId: String,
        request: SaveSongProjectRequest,
    ): SongProjectDto = client.put("$apiRoot/projects/$projectId") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

    override suspend fun deleteProject(token: String, projectId: String) {
        client.delete("$apiRoot/projects/$projectId") { bearerAuth(token) }
    }

    override suspend fun removeMember(token: String, projectId: String, userId: String) {
        client.delete("$apiRoot/projects/$projectId/members/$userId") { bearerAuth(token) }
    }

    override suspend fun invite(
        token: String,
        projectId: String,
        request: CreateInvitationRequest,
    ): InvitationDto = client.post("$apiRoot/projects/$projectId/invitations") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()

    override suspend fun acceptInvitation(
        token: String,
        request: AcceptInvitationRequest,
    ): SongProjectDto = client.post("$apiRoot/invitations/accept") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(request)
    }.body()
}

fun defaultProjectHttpClient(): HttpClient = HttpClient {
    expectSuccess = true
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        })
    }
}
