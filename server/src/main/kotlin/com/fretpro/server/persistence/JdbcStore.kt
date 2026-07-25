package com.fretpro.server.persistence

import com.fretpro.server.BadRequestException
import com.fretpro.server.ConflictException
import com.fretpro.server.ForbiddenException
import com.fretpro.server.NotFoundException
import com.fretpro.server.Store
import com.fretpro.server.UserRecord
import com.fretpro.shared.AdminProjectSummaryDto
import com.fretpro.shared.AdminUserDto
import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.InvitationDto
import com.fretpro.shared.ProjectMemberDto
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SongProjectDto
import com.fretpro.shared.SongSectionDto
import com.fretpro.shared.SystemRole
import com.fretpro.shared.UserDto
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

data class DatabaseConfig(
    val jdbcUrl: String,
    val user: String,
    val password: String,
    val maximumPoolSize: Int = 10,
) {
    companion object {
        fun fromEnvironment(): DatabaseConfig = DatabaseConfig(
            jdbcUrl = System.getenv("DATABASE_URL")
                ?: "jdbc:postgresql://localhost:5432/fretpro",
            user = System.getenv("DATABASE_USER") ?: "fretpro",
            password = System.getenv("DATABASE_PASSWORD") ?: "fretpro",
            maximumPoolSize = System.getenv("DATABASE_POOL_SIZE")?.toIntOrNull() ?: 10,
        )
    }
}

class JdbcStore private constructor(
    private val dataSource: HikariDataSource,
) : Store {
    companion object {
        fun connect(config: DatabaseConfig): JdbcStore {
            Flyway.configure()
                .dataSource(config.jdbcUrl, config.user, config.password)
                .load()
                .migrate()

            val hikari = HikariConfig().apply {
                jdbcUrl = config.jdbcUrl
                username = config.user
                password = config.password
                maximumPoolSize = config.maximumPoolSize
                minimumIdle = 1
                transactionIsolation = "TRANSACTION_READ_COMMITTED"
            }
            return JdbcStore(HikariDataSource(hikari))
        }
    }

    override fun createUser(
        email: String,
        displayName: String,
        passwordHash: String,
    ): UserRecord = transaction { connection ->
        val id = UUID.randomUUID()
        try {
            connection.prepareStatement(
                """
                INSERT INTO app_user (id, email, display_name, password_hash)
                VALUES (?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, id)
                statement.setString(2, email)
                statement.setString(3, displayName)
                statement.setString(4, passwordHash)
                statement.executeUpdate()
            }
        } catch (exception: SQLException) {
            if (exception.sqlState == "23505") {
                throw ConflictException("email_exists", "An account already exists for this email.")
            }
            throw exception
        }
        UserRecord(UserDto(id.toString(), email, displayName), passwordHash)
    }

    override fun findUserByEmail(email: String): UserRecord? = read { connection ->
        connection.prepareStatement(
            """
            SELECT id, email, display_name, system_role, password_hash
            FROM app_user
            WHERE email = ?
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, email)
            statement.executeQuery().use { result ->
                if (!result.next()) return@read null
                result.toUserRecord()
            }
        }
    }

    override fun createSession(userId: String, tokenHash: String, expiresAt: Instant) {
        transaction { connection ->
            connection.prepareStatement(
                """
                INSERT INTO user_session (id, user_id, token_hash, expires_at)
                VALUES (?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, UUID.randomUUID())
                statement.setObject(2, userId.toUuid("user"))
                statement.setString(3, tokenHash)
                statement.setInstant(4, expiresAt)
                statement.executeUpdate()
            }
        }
    }

    override fun findUserBySession(tokenHash: String, now: Instant): UserDto? = read { connection ->
        connection.prepareStatement(
            """
            SELECT u.id, u.email, u.display_name, u.system_role
            FROM user_session s
            JOIN app_user u ON u.id = s.user_id
            WHERE s.token_hash = ? AND s.expires_at > ?
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, tokenHash)
            statement.setInstant(2, now)
            statement.executeQuery().use { result ->
                if (!result.next()) return@read null
                result.toUser()
            }
        }
    }

    override fun deleteSession(tokenHash: String) {
        transaction { connection ->
            connection.prepareStatement("DELETE FROM user_session WHERE token_hash = ?").use { statement ->
                statement.setString(1, tokenHash)
                statement.executeUpdate()
            }
        }
    }

    override fun listProjects(userId: String): List<SongProjectDto> = read { connection ->
        val ids = connection.prepareStatement(
            """
            SELECT p.id
            FROM song_project p
            JOIN project_member m ON m.project_id = p.id
            WHERE m.user_id = ? AND p.deleted_at IS NULL
            ORDER BY p.updated_at DESC
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, userId.toUuid("user"))
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) add(result.getObject("id", UUID::class.java))
                }
            }
        }
        ids.map { loadProject(connection, userId.toUuid("user"), it) }
    }

    override fun getProject(userId: String, projectId: String): SongProjectDto = read { connection ->
        loadProject(connection, userId.toUuid("user"), projectId.toUuid("project"))
    }

    override fun createProject(
        userId: String,
        request: CreateSongProjectRequest,
        now: Instant,
    ): SongProjectDto = transaction { connection ->
        val ownerId = userId.toUuid("user")
        val projectId = UUID.randomUUID()
        connection.prepareStatement(
            """
            INSERT INTO song_project (id, title, revision, owner_id, created_at, updated_at)
            VALUES (?, ?, 1, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.setString(2, request.title.trim())
            statement.setObject(3, ownerId)
            statement.setInstant(4, now)
            statement.setInstant(5, now)
            statement.executeUpdate()
        }
        connection.prepareStatement(
            """
            INSERT INTO project_member (project_id, user_id, role, joined_at)
            VALUES (?, ?, 'OWNER', ?)
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.setObject(2, ownerId)
            statement.setInstant(3, now)
            statement.executeUpdate()
        }
        insertSections(connection, projectId, request.sections)
        loadProject(connection, ownerId, projectId)
    }

    override fun saveProject(
        userId: String,
        projectId: String,
        request: SaveSongProjectRequest,
        now: Instant,
    ): SongProjectDto = transaction { connection ->
        val memberId = userId.toUuid("user")
        val id = projectId.toUuid("project")
        val access = projectAccess(connection, memberId, id, lock = true)
        if (access.role == ProjectRole.VIEWER) throw ForbiddenException("Viewers cannot edit projects.")
        if (access.revision != request.expectedRevision) {
            throw ConflictException(
                "revision_conflict",
                "This project changed since it was loaded. Refresh it before saving again.",
            )
        }
        connection.prepareStatement(
            """
            UPDATE song_project
            SET title = ?, revision = revision + 1, updated_at = ?
            WHERE id = ? AND deleted_at IS NULL
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, request.title.trim())
            statement.setInstant(2, now)
            statement.setObject(3, id)
            if (statement.executeUpdate() != 1) throw NotFoundException("Project not found.")
        }
        connection.prepareStatement("DELETE FROM song_section WHERE project_id = ?").use { statement ->
            statement.setObject(1, id)
            statement.executeUpdate()
        }
        insertSections(connection, id, request.sections)
        loadProject(connection, memberId, id)
    }

    override fun deleteProject(userId: String, projectId: String, now: Instant) {
        transaction { connection ->
            val memberId = userId.toUuid("user")
            val id = projectId.toUuid("project")
            val access = projectAccess(connection, memberId, id, lock = true)
            if (access.role != ProjectRole.OWNER) {
                throw ForbiddenException("Only the project owner can delete it.")
            }
            connection.prepareStatement(
                """
                UPDATE song_project
                SET deleted_at = ?, updated_at = ?, revision = revision + 1
                WHERE id = ?
                """.trimIndent(),
            ).use { statement ->
                statement.setInstant(1, now)
                statement.setInstant(2, now)
                statement.setObject(3, id)
                statement.executeUpdate()
            }
        }
    }

    override fun removeMember(userId: String, projectId: String, memberId: String) {
        transaction { connection ->
            val requesterId = userId.toUuid("user")
            val id = projectId.toUuid("project")
            val member = memberId.toUuid("user")
            val access = projectAccess(connection, requesterId, id, lock = true)
            if (access.role != ProjectRole.OWNER) {
                throw ForbiddenException("Only the project owner can remove members.")
            }
            if (member == requesterId) {
                throw BadRequestException("cannot_remove_owner", "The project owner cannot be removed.")
            }
            val removed = connection.prepareStatement(
                "DELETE FROM project_member WHERE project_id = ? AND user_id = ? AND role <> 'OWNER'",
            ).use { statement ->
                statement.setObject(1, id)
                statement.setObject(2, member)
                statement.executeUpdate()
            }
            if (removed == 0) throw NotFoundException("Project member not found.")
        }
    }

    override fun listAdminUsers(requesterId: String): List<AdminUserDto> = read { connection ->
        requireSystemAdmin(connection, requesterId.toUuid("user"))
        connection.prepareStatement(
            """
            SELECT
                u.id,
                u.email,
                u.display_name,
                u.system_role,
                u.created_at,
                COUNT(p.id) FILTER (WHERE p.deleted_at IS NULL) AS active_project_count
            FROM app_user u
            LEFT JOIN project_member m ON m.user_id = u.id
            LEFT JOIN song_project p ON p.id = m.project_id
            GROUP BY u.id
            ORDER BY u.created_at DESC
            """.trimIndent(),
        ).use { statement ->
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            AdminUserDto(
                                user = result.toUser(),
                                createdAt = result.instant("created_at").toString(),
                                activeProjectCount = result.getInt("active_project_count"),
                            ),
                        )
                    }
                }
            }
        }
    }

    override fun listAdminProjects(requesterId: String): List<AdminProjectSummaryDto> =
        read { connection ->
            requireSystemAdmin(connection, requesterId.toUuid("user"))
            connection.prepareStatement(
                """
                SELECT
                    p.id,
                    p.title,
                    p.revision,
                    p.created_at,
                    p.updated_at,
                    p.deleted_at,
                    owner.id AS owner_id,
                    owner.email AS owner_email,
                    owner.display_name AS owner_display_name,
                    owner.system_role AS owner_system_role,
                    COUNT(m.user_id) AS member_count
                FROM song_project p
                JOIN app_user owner ON owner.id = p.owner_id
                JOIN project_member m ON m.project_id = p.id
                GROUP BY p.id, owner.id
                ORDER BY p.updated_at DESC
                """.trimIndent(),
            ).use { statement ->
                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) {
                            add(
                                AdminProjectSummaryDto(
                                    id = result.getObject("id", UUID::class.java).toString(),
                                    title = result.getString("title"),
                                    owner = UserDto(
                                        id = result.getObject("owner_id", UUID::class.java).toString(),
                                        email = result.getString("owner_email"),
                                        displayName = result.getString("owner_display_name"),
                                        systemRole = SystemRole.valueOf(result.getString("owner_system_role")),
                                    ),
                                    revision = result.getLong("revision"),
                                    memberCount = result.getInt("member_count"),
                                    createdAt = result.instant("created_at").toString(),
                                    updatedAt = result.instant("updated_at").toString(),
                                    deletedAt = result.nullableInstant("deleted_at")?.toString(),
                                ),
                            )
                        }
                    }
                }
            }
        }

    override fun setSystemRole(
        requesterId: String,
        userId: String,
        role: SystemRole,
    ): UserDto = transaction { connection ->
        val requester = requesterId.toUuid("user")
        val target = userId.toUuid("user")
        requireSystemAdmin(connection, requester)
        if (requester == target) {
            throw BadRequestException(
                "cannot_change_own_role",
                "Administrators cannot change their own system role.",
            )
        }
        connection.prepareStatement(
            """
            UPDATE app_user
            SET system_role = ?
            WHERE id = ?
            RETURNING id, email, display_name, system_role
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, role.name)
            statement.setObject(2, target)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("User not found.")
                result.toUser()
            }
        }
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
    ): InvitationDto = transaction { connection ->
        val inviterId = userId.toUuid("user")
        val id = projectId.toUuid("project")
        val access = projectAccess(connection, inviterId, id, lock = false)
        if (access.role != ProjectRole.OWNER) {
            throw ForbiddenException("Only the project owner can invite members.")
        }
        val invitationId = UUID.randomUUID()
        connection.prepareStatement(
            """
            DELETE FROM project_invitation
            WHERE project_id = ? AND email = ? AND accepted_at IS NULL AND expires_at <= ?
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, id)
            statement.setString(2, email)
            statement.setInstant(3, now)
            statement.executeUpdate()
        }
        try {
            connection.prepareStatement(
                """
                INSERT INTO project_invitation
                    (id, project_id, email, role, token_hash, invited_by, created_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, invitationId)
                statement.setObject(2, id)
                statement.setString(3, email)
                statement.setString(4, role.name)
                statement.setString(5, tokenHash)
                statement.setObject(6, inviterId)
                statement.setInstant(7, now)
                statement.setInstant(8, expiresAt)
                statement.executeUpdate()
            }
        } catch (exception: SQLException) {
            if (exception.sqlState == "23505") {
                throw ConflictException(
                    "invitation_exists",
                    "A pending invitation already exists for this email and project.",
                )
            }
            throw exception
        }
        InvitationDto(
            id = invitationId.toString(),
            projectId = id.toString(),
            projectTitle = access.title,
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
    ): SongProjectDto = transaction { connection ->
        val memberId = userId.toUuid("user")
        data class PendingInvitation(
            val id: UUID,
            val projectId: UUID,
            val email: String,
            val role: ProjectRole,
            val expiresAt: Instant,
        )
        val invitation = connection.prepareStatement(
            """
            SELECT id, project_id, email, role, expires_at
            FROM project_invitation
            WHERE token_hash = ? AND accepted_at IS NULL
            FOR UPDATE
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, tokenHash)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("Invitation not found or already used.")
                PendingInvitation(
                    id = result.getObject("id", UUID::class.java),
                    projectId = result.getObject("project_id", UUID::class.java),
                    email = result.getString("email"),
                    role = ProjectRole.valueOf(result.getString("role")),
                    expiresAt = result.getObject("expires_at", java.time.OffsetDateTime::class.java).toInstant(),
                )
            }
        }
        if (!invitation.expiresAt.isAfter(now)) {
            throw ConflictException("invitation_expired", "This invitation has expired.")
        }
        val userEmail = connection.prepareStatement("SELECT email FROM app_user WHERE id = ?").use { statement ->
            statement.setObject(1, memberId)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("User not found.")
                result.getString("email")
            }
        }
        if (userEmail != invitation.email) {
            throw ForbiddenException("Sign in with the email address that was invited.")
        }
        connection.prepareStatement(
            """
            INSERT INTO project_member (project_id, user_id, role, joined_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (project_id, user_id) DO UPDATE SET
                role = CASE
                    WHEN project_member.role = 'OWNER' THEN project_member.role
                    ELSE EXCLUDED.role
                END
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, invitation.projectId)
            statement.setObject(2, memberId)
            statement.setString(3, invitation.role.name)
            statement.setInstant(4, now)
            statement.executeUpdate()
        }
        connection.prepareStatement(
            "UPDATE project_invitation SET accepted_at = ?, accepted_by = ? WHERE id = ?",
        ).use { statement ->
            statement.setInstant(1, now)
            statement.setObject(2, memberId)
            statement.setObject(3, invitation.id)
            statement.executeUpdate()
        }
        loadProject(connection, memberId, invitation.projectId)
    }

    override fun close() {
        dataSource.close()
    }

    private data class ProjectAccess(
        val role: ProjectRole,
        val revision: Long,
        val title: String,
    )

    private fun projectAccess(
        connection: Connection,
        userId: UUID,
        projectId: UUID,
        lock: Boolean,
    ): ProjectAccess {
        val suffix = if (lock) " FOR UPDATE OF p" else ""
        return connection.prepareStatement(
            """
            SELECT p.title, p.revision, m.role
            FROM song_project p
            JOIN project_member m ON m.project_id = p.id
            WHERE p.id = ? AND m.user_id = ? AND p.deleted_at IS NULL
            $suffix
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("Project not found.")
                ProjectAccess(
                    role = ProjectRole.valueOf(result.getString("role")),
                    revision = result.getLong("revision"),
                    title = result.getString("title"),
                )
            }
        }
    }

    private fun loadProject(
        connection: Connection,
        userId: UUID,
        projectId: UUID,
    ): SongProjectDto {
        val header = connection.prepareStatement(
            """
            SELECT p.id, p.title, p.revision, p.created_at, p.updated_at, p.deleted_at, m.role
            FROM song_project p
            JOIN project_member m ON m.project_id = p.id
            WHERE p.id = ? AND m.user_id = ? AND p.deleted_at IS NULL
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("Project not found.")
                ProjectHeader(
                    id = result.getObject("id", UUID::class.java),
                    title = result.getString("title"),
                    revision = result.getLong("revision"),
                    role = ProjectRole.valueOf(result.getString("role")),
                    createdAt = result.instant("created_at"),
                    updatedAt = result.instant("updated_at"),
                )
            }
        }
        val sections = connection.prepareStatement(
            """
            SELECT id, position, label, root, scale_type, notes
            FROM song_section
            WHERE project_id = ?
            ORDER BY position
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            SongSectionDto(
                                id = result.getObject("id", UUID::class.java).toString(),
                                order = result.getInt("position"),
                                label = result.getString("label"),
                                root = result.getString("root"),
                                scaleType = result.getString("scale_type"),
                                notes = result.getString("notes"),
                            ),
                        )
                    }
                }
            }
        }
        val members = connection.prepareStatement(
            """
            SELECT u.id, u.email, u.display_name, u.system_role, m.role
            FROM project_member m
            JOIN app_user u ON u.id = m.user_id
            WHERE m.project_id = ?
            ORDER BY
                CASE m.role WHEN 'OWNER' THEN 0 WHEN 'EDITOR' THEN 1 ELSE 2 END,
                u.display_name
            """.trimIndent(),
        ).use { statement ->
            statement.setObject(1, projectId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            ProjectMemberDto(
                                user = result.toUser(),
                                role = ProjectRole.valueOf(result.getString("role")),
                            ),
                        )
                    }
                }
            }
        }
        return SongProjectDto(
            id = header.id.toString(),
            title = header.title,
            revision = header.revision,
            role = header.role,
            sections = sections,
            members = members,
            createdAt = header.createdAt.toString(),
            updatedAt = header.updatedAt.toString(),
        )
    }

    private data class ProjectHeader(
        val id: UUID,
        val title: String,
        val revision: Long,
        val role: ProjectRole,
        val createdAt: Instant,
        val updatedAt: Instant,
    )

    private fun insertSections(
        connection: Connection,
        projectId: UUID,
        sections: List<SongSectionDto>,
    ) {
        if (sections.isEmpty()) return
        connection.prepareStatement(
            """
            INSERT INTO song_section (id, project_id, position, label, root, scale_type, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { statement ->
            sections.sortedBy { it.order }.forEach { section ->
                statement.setObject(
                    1,
                    if (section.id.isBlank()) UUID.randomUUID() else section.id.toUuid("section"),
                )
                statement.setObject(2, projectId)
                statement.setInt(3, section.order)
                statement.setString(4, section.label.trim())
                statement.setString(5, section.root.trim())
                statement.setString(6, section.scaleType.trim())
                statement.setString(7, section.notes?.trim()?.takeIf(String::isNotEmpty))
                statement.addBatch()
            }
            statement.executeBatch()
        }
    }

    private fun requireSystemAdmin(connection: Connection, userId: UUID) {
        val role = connection.prepareStatement(
            "SELECT system_role FROM app_user WHERE id = ?",
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) throw NotFoundException("User not found.")
                SystemRole.valueOf(result.getString("system_role"))
            }
        }
        if (role != SystemRole.ADMIN) {
            throw ForbiddenException("Administrator access is required.")
        }
    }

    private fun <T> read(block: (Connection) -> T): T =
        dataSource.connection.use(block)

    private fun <T> transaction(block: (Connection) -> T): T =
        dataSource.connection.use { connection ->
            connection.autoCommit = false
            try {
                val result = block(connection)
                connection.commit()
                result
            } catch (throwable: Throwable) {
                connection.rollback()
                throw throwable
            }
        }
}

private fun ResultSet.toUser(): UserDto = UserDto(
    id = getObject("id", UUID::class.java).toString(),
    email = getString("email"),
    displayName = getString("display_name"),
    systemRole = SystemRole.valueOf(getString("system_role")),
)

private fun ResultSet.toUserRecord(): UserRecord =
    UserRecord(toUser(), getString("password_hash"))

private fun ResultSet.instant(column: String): Instant =
    getObject(column, java.time.OffsetDateTime::class.java).toInstant()

private fun ResultSet.nullableInstant(column: String): Instant? =
    getObject(column, java.time.OffsetDateTime::class.java)?.toInstant()

private fun java.sql.PreparedStatement.setInstant(index: Int, instant: Instant) {
    setObject(index, OffsetDateTime.ofInstant(instant, ZoneOffset.UTC))
}

private fun String.toUuid(kind: String): UUID =
    try {
        UUID.fromString(this)
    } catch (_: IllegalArgumentException) {
        throw BadRequestException("invalid_${kind}_id", "Invalid $kind ID.")
    }
