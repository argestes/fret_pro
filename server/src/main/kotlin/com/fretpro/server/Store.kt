package com.fretpro.server

import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.AdminProjectSummaryDto
import com.fretpro.shared.AdminUserDto
import com.fretpro.shared.InvitationDto
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SongProjectDto
import com.fretpro.shared.SystemRole
import com.fretpro.shared.UserDto
import java.time.Instant

data class UserRecord(
    val user: UserDto,
    val passwordHash: String,
)

interface Store : AutoCloseable {
    fun createUser(email: String, displayName: String, passwordHash: String): UserRecord
    fun findUserByEmail(email: String): UserRecord?
    fun createSession(userId: String, tokenHash: String, expiresAt: Instant)
    fun findUserBySession(tokenHash: String, now: Instant): UserDto?
    fun deleteSession(tokenHash: String)

    fun listProjects(userId: String): List<SongProjectDto>
    fun getProject(userId: String, projectId: String): SongProjectDto
    fun createProject(userId: String, request: CreateSongProjectRequest, now: Instant): SongProjectDto
    fun saveProject(
        userId: String,
        projectId: String,
        request: SaveSongProjectRequest,
        now: Instant,
    ): SongProjectDto
    fun deleteProject(userId: String, projectId: String, now: Instant)
    fun removeMember(userId: String, projectId: String, memberId: String)

    fun listAdminUsers(requesterId: String): List<AdminUserDto>
    fun listAdminProjects(requesterId: String): List<AdminProjectSummaryDto>
    fun setSystemRole(requesterId: String, userId: String, role: SystemRole): UserDto

    fun createInvitation(
        userId: String,
        projectId: String,
        email: String,
        role: ProjectRole,
        tokenHash: String,
        expiresAt: Instant,
        now: Instant,
        rawToken: String,
    ): InvitationDto

    fun acceptInvitation(
        userId: String,
        tokenHash: String,
        now: Instant,
    ): SongProjectDto

    override fun close() = Unit
}
