package com.fretpro.shared

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ContractsTest {
    @Test
    fun songProjectContractRoundTripsOnCommonPlatforms() {
        val project = SongProjectDto(
            id = "project-1",
            title = "Friday rehearsal",
            revision = 3,
            role = ProjectRole.EDITOR,
            sections = listOf(
                SongSectionDto(
                    id = "section-1",
                    order = 0,
                    label = "Verse",
                    root = "E",
                    scaleType = "MINOR_PENTATONIC",
                    notes = "Keep this sparse",
                ),
            ),
            members = emptyList(),
            createdAt = "2026-07-25T10:00:00Z",
            updatedAt = "2026-07-25T10:05:00Z",
        )

        assertEquals(project, Json.decodeFromString(Json.encodeToString(project)))
    }
}
