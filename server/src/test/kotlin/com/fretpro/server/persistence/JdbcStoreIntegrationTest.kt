package com.fretpro.server.persistence

import com.fretpro.server.ForbiddenException
import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.ProjectRole
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SongSectionDto
import java.time.Instant
import java.sql.DriverManager
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class JdbcStoreIntegrationTest {
    @Test
    fun migrationAndCollaborationFlowUsePostgres() {
        val jdbcUrl = System.getenv("TEST_DATABASE_URL") ?: return
        val config = DatabaseConfig(
            jdbcUrl = jdbcUrl,
            user = System.getenv("TEST_DATABASE_USER") ?: "fretpro",
            password = System.getenv("TEST_DATABASE_PASSWORD") ?: "fretpro",
            maximumPoolSize = 2,
        )
        JdbcStore.connect(config).use { store ->
            val now = Instant.parse("2026-07-25T10:00:00Z")
            val owner = store.createUser("owner@example.com", "Owner", "test-hash").user
            val friend = store.createUser("friend@example.com", "Friend", "test-hash").user
            DriverManager.getConnection(config.jdbcUrl, config.user, config.password).use { connection ->
                connection.prepareStatement(
                    "UPDATE app_user SET system_role = 'ADMIN' WHERE id = ?",
                ).use { statement ->
                    statement.setObject(1, UUID.fromString(owner.id))
                    statement.executeUpdate()
                }
            }
            val project = store.createProject(
                owner.id,
                CreateSongProjectRequest(
                    title = "Postgres song",
                    sections = listOf(
                        SongSectionDto(
                            order = 0,
                            label = "Verse",
                            root = "E",
                            scaleType = "MINOR_PENTATONIC",
                        ),
                    ),
                ),
                now,
            )
            assertEquals(ProjectRole.OWNER, project.role)
            assertEquals(1, project.revision)

            store.createInvitation(
                userId = owner.id,
                projectId = project.id,
                email = friend.email,
                role = ProjectRole.EDITOR,
                tokenHash = "a".repeat(64),
                expiresAt = now.plusSeconds(3_600),
                now = now,
                rawToken = "invite-token",
            )
            val accepted = store.acceptInvitation(
                userId = friend.id,
                tokenHash = "a".repeat(64),
                now = now,
            )
            assertEquals(ProjectRole.EDITOR, accepted.role)

            val saved = store.saveProject(
                userId = friend.id,
                projectId = project.id,
                request = SaveSongProjectRequest(
                    title = project.title,
                    expectedRevision = project.revision,
                    sections = project.sections + SongSectionDto(
                        order = 1,
                        label = "Chorus",
                        root = "G",
                        scaleType = "MAJOR",
                    ),
                ),
                now = now.plusSeconds(60),
            )
            assertEquals(2, saved.revision)
            assertEquals(listOf("Verse", "Chorus"), saved.sections.map { it.label })
            assertEquals(2, store.getProject(owner.id, project.id).members.size)
            assertEquals(listOf(project.id), store.listAdminProjects(owner.id).map { it.id })
            assertFailsWith<ForbiddenException> { store.listAdminUsers(friend.id) }
        }
    }
}
