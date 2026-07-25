package com.fretpro.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

interface AdminApi {
    suspend fun listUsers(token: String): List<AdminUserDto>
    suspend fun listProjects(token: String): List<AdminProjectSummaryDto>
    suspend fun setUserRole(token: String, userId: String, role: SystemRole): UserDto
}

class KtorAdminApi(
    baseUrl: String,
    private val client: HttpClient = defaultProjectHttpClient(),
) : AdminApi {
    private val apiRoot = baseUrl.trimEnd('/') + "/v1/admin"

    override suspend fun listUsers(token: String): List<AdminUserDto> =
        client.get("$apiRoot/users") { bearerAuth(token) }.body()

    override suspend fun listProjects(token: String): List<AdminProjectSummaryDto> =
        client.get("$apiRoot/projects") { bearerAuth(token) }.body()

    override suspend fun setUserRole(
        token: String,
        userId: String,
        role: SystemRole,
    ): UserDto = client.patch("$apiRoot/users/$userId/role") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(SetSystemRoleRequest(role))
    }.body()
}
