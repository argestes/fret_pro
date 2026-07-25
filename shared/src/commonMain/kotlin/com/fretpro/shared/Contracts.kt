package com.fretpro.shared

import kotlinx.serialization.Serializable

@Serializable
enum class ProjectRole {
    OWNER,
    EDITOR,
    VIEWER,
}

@Serializable
enum class SystemRole {
    USER,
    ADMIN,
}

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val displayName: String,
    val systemRole: SystemRole = SystemRole.USER,
)

@Serializable
data class AuthRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String,
)

@Serializable
data class AuthSessionDto(
    val token: String,
    val expiresAt: String,
    val user: UserDto,
)

@Serializable
data class SongSectionDto(
    val id: String = "",
    val order: Int,
    val label: String,
    val root: String,
    val scaleType: String,
    val notes: String? = null,
)

@Serializable
data class ProjectMemberDto(
    val user: UserDto,
    val role: ProjectRole,
)

@Serializable
data class SongProjectDto(
    val id: String,
    val title: String,
    val revision: Long,
    val role: ProjectRole,
    val sections: List<SongSectionDto>,
    val members: List<ProjectMemberDto>,
    val createdAt: String,
    val updatedAt: String,
    val deletedAt: String? = null,
)

@Serializable
data class SaveSongProjectRequest(
    val title: String,
    val expectedRevision: Long,
    val sections: List<SongSectionDto>,
)

@Serializable
data class CreateSongProjectRequest(
    val title: String,
    val sections: List<SongSectionDto> = emptyList(),
)

@Serializable
data class CreateInvitationRequest(
    val email: String,
    val role: ProjectRole = ProjectRole.EDITOR,
)

@Serializable
data class InvitationDto(
    val id: String,
    val projectId: String,
    val projectTitle: String,
    val email: String,
    val role: ProjectRole,
    val expiresAt: String,
    val inviteToken: String? = null,
)

@Serializable
data class AcceptInvitationRequest(
    val token: String,
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
)

@Serializable
data class AdminUserDto(
    val user: UserDto,
    val createdAt: String,
    val activeProjectCount: Int,
)

@Serializable
data class AdminProjectSummaryDto(
    val id: String,
    val title: String,
    val owner: UserDto,
    val revision: Long,
    val memberCount: Int,
    val createdAt: String,
    val updatedAt: String,
    val deletedAt: String? = null,
)

@Serializable
data class SetSystemRoleRequest(
    val role: SystemRole,
)
