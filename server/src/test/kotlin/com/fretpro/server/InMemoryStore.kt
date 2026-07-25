package com.fretpro.server

import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.AdminProjectSummaryDto
import com.fretpro.shared.AdminUserDto
import com.fretpro.shared.InvitationDto
import com.fretpro.shared.ProjectMemberDto
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SongProjectDto
import com.fretpro.shared.UserDto
import com.fretpro.shared.SystemRole
import java.time.Instant
import java.util.UUID

class InMemoryStore : Store {
    private val users = linkedMapOf<String, UserRecord>()
    private val sessions = mutableMapOf<String, Pair<String, Instant>>()
    private val projects = linkedMapOf<String, MutableProject>()
    private val invitations = mutableMapOf<String, PendingInvitation>()
    private val userCreatedAt = mutableMapOf<String, Instant>()

    override fun createUser(email: String, displayName: String, passwordHash: String): UserRecord {
        if (users.values.any { it.user.email == email }) {
            throw ConflictException("email_exists", "An account already exists for this email.")
        }
        val record = UserRecord(
            UserDto(UUID.randomUUID().toString(), email, displayName),
            passwordHash,
        )
        users[record.user.id] = record
        userCreatedAt[record.user.id] = Instant.now()
        return record
    }

    override fun findUserByEmail(email: String): UserRecord? =
        users.values.firstOrNull { it.user.email == email }

    override fun createSession(userId: String, tokenHash: String, expiresAt: Instant) {
        sessions[tokenHash] = userId to expiresAt
    }

    override fun findUserBySession(tokenHash: String, now: Instant): UserDto? =
        sessions[tokenHash]
            ?.takeIf { it.second.isAfter(now) }
            ?.first
            ?.let(users::get)
            ?.user

    override fun deleteSession(tokenHash: String) {
        sessions.remove(tokenHash)
    }

    override fun listProjects(userId: String): List<SongProjectDto> =
        projects.values
            .filter { userId in it.members && it.deletedAt == null }
            .sortedByDescending { it.updatedAt }
            .map { it.toDto(userId) }

    override fun getProject(userId: String, projectId: String): SongProjectDto =
        requireProject(userId, projectId).toDto(userId)

    override fun createProject(
        userId: String,
        request: CreateSongProjectRequest,
        now: Instant,
    ): SongProjectDto {
        val id = UUID.randomUUID().toString()
        val project = MutableProject(
            id = id,
            title = request.title,
            revision = 1,
            sections = request.sections.mapIndexed { index, section ->
                section.copy(
                    id = section.id.ifBlank { UUID.randomUUID().toString() },
                    order = index,
                )
            },
            members = linkedMapOf(userId to ProjectRole.OWNER),
            createdAt = now,
            updatedAt = now,
        )
        projects[id] = project
        return project.toDto(userId)
    }

    override fun saveProject(
        userId: String,
        projectId: String,
        request: SaveSongProjectRequest,
        now: Instant,
    ): SongProjectDto {
        val project = requireProject(userId, projectId)
        if (project.members[userId] == ProjectRole.VIEWER) {
            throw ForbiddenException("Viewers cannot edit projects.")
        }
        if (project.revision != request.expectedRevision) {
            throw ConflictException(
                "revision_conflict",
                "This project changed since it was loaded. Refresh it before saving again.",
            )
        }
        project.title = request.title
        project.sections = request.sections.map {
            it.copy(id = it.id.ifBlank { UUID.randomUUID().toString() })
        }
        project.revision++
        project.updatedAt = now
        return project.toDto(userId)
    }

    override fun deleteProject(userId: String, projectId: String, now: Instant) {
        val project = requireProject(userId, projectId)
        if (project.members[userId] != ProjectRole.OWNER) {
            throw ForbiddenException("Only the project owner can delete it.")
        }
        project.deletedAt = now
        project.updatedAt = now
        project.revision++
    }

    override fun removeMember(userId: String, projectId: String, memberId: String) {
        val project = requireProject(userId, projectId)
        if (project.members[userId] != ProjectRole.OWNER) {
            throw ForbiddenException("Only the project owner can remove members.")
        }
        if (memberId == userId) {
            throw BadRequestException("cannot_remove_owner", "The project owner cannot be removed.")
        }
        if (project.members.remove(memberId) == null) {
            throw NotFoundException("Project member not found.")
        }
    }

    override fun listAdminUsers(requesterId: String): List<AdminUserDto> {
        requireAdmin(requesterId)
        return users.values.map { record ->
            AdminUserDto(
                user = record.user,
                createdAt = userCreatedAt.getValue(record.user.id).toString(),
                activeProjectCount = projects.values.count {
                    record.user.id in it.members && it.deletedAt == null
                },
            )
        }
    }

    override fun listAdminProjects(requesterId: String): List<AdminProjectSummaryDto> {
        requireAdmin(requesterId)
        return projects.values.map { project ->
            val ownerId = project.members.entries.first { it.value == ProjectRole.OWNER }.key
            AdminProjectSummaryDto(
                id = project.id,
                title = project.title,
                owner = users.getValue(ownerId).user,
                revision = project.revision,
                memberCount = project.members.size,
                createdAt = project.createdAt.toString(),
                updatedAt = project.updatedAt.toString(),
                deletedAt = project.deletedAt?.toString(),
            )
        }
    }

    override fun setSystemRole(
        requesterId: String,
        userId: String,
        role: SystemRole,
    ): UserDto {
        requireAdmin(requesterId)
        if (requesterId == userId) {
            throw BadRequestException(
                "cannot_change_own_role",
                "Administrators cannot change their own system role.",
            )
        }
        val record = users[userId] ?: throw NotFoundException("User not found.")
        val updated = record.copy(user = record.user.copy(systemRole = role))
        users[userId] = updated
        return updated.user
    }

    fun promoteForTest(userId: String) {
        val record = users.getValue(userId)
        users[userId] = record.copy(user = record.user.copy(systemRole = SystemRole.ADMIN))
    }

    override fun createInvitation(
        userId: String,
        projectId: String,
        email: String,
        role: ProjectRole,
        tokenHash: String,
        expiresAt: Instant,
        now: Instant,
        rawToken: String,
    ): InvitationDto {
        val project = requireProject(userId, projectId)
        if (project.members[userId] != ProjectRole.OWNER) {
            throw ForbiddenException("Only the project owner can invite members.")
        }
        val id = UUID.randomUUID().toString()
        invitations[tokenHash] = PendingInvitation(id, projectId, email, role, expiresAt)
        return InvitationDto(
            id = id,
            projectId = projectId,
            projectTitle = project.title,
            email = email,
            role = role,
            expiresAt = expiresAt.toString(),
            inviteToken = rawToken,
        )
    }

    override fun acceptInvitation(
        userId: String,
        tokenHash: String,
        now: Instant,
    ): SongProjectDto {
        val invitation = invitations[tokenHash]
            ?: throw NotFoundException("Invitation not found or already used.")
        if (!invitation.expiresAt.isAfter(now)) {
            throw ConflictException("invitation_expired", "This invitation has expired.")
        }
        val user = users[userId]?.user ?: throw NotFoundException("User not found.")
        if (user.email != invitation.email) {
            throw ForbiddenException("Sign in with the email address that was invited.")
        }
        val project = projects[invitation.projectId] ?: throw NotFoundException("Project not found.")
        project.members.putIfAbsent(userId, invitation.role)
        invitations.remove(tokenHash)
        return project.toDto(userId)
    }

    private fun requireProject(userId: String, projectId: String): MutableProject {
        val project = projects[projectId]
        if (project == null || project.deletedAt != null || userId !in project.members) {
            throw NotFoundException("Project not found.")
        }
        return project
    }

    private fun requireAdmin(userId: String) {
        if (users[userId]?.user?.systemRole != SystemRole.ADMIN) {
            throw ForbiddenException("Administrator access is required.")
        }
    }

    private fun MutableProject.toDto(userId: String): SongProjectDto =
        SongProjectDto(
            id = id,
            title = title,
            revision = revision,
            role = members.getValue(userId),
            sections = sections,
            members = members.map { (memberId, role) ->
                ProjectMemberDto(users.getValue(memberId).user, role)
            },
            createdAt = createdAt.toString(),
            updatedAt = updatedAt.toString(),
            deletedAt = deletedAt?.toString(),
        )

    private data class MutableProject(
        val id: String,
        var title: String,
        var revision: Long,
        var sections: List<com.fretpro.shared.SongSectionDto>,
        val members: LinkedHashMap<String, ProjectRole>,
        val createdAt: Instant,
        var updatedAt: Instant,
        var deletedAt: Instant? = null,
    )

    private data class PendingInvitation(
        val id: String,
        val projectId: String,
        val email: String,
        val role: ProjectRole,
        val expiresAt: Instant,
    )
}
