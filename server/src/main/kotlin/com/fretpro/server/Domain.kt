package com.fretpro.server

import com.fretpro.shared.ApiError
import com.fretpro.shared.CreateSongProjectRequest
import com.fretpro.shared.SaveSongProjectRequest
import com.fretpro.shared.SongSectionDto
import io.ktor.http.HttpStatusCode

open class ApiException(
    val status: HttpStatusCode,
    val error: ApiError,
) : RuntimeException(error.message)

class BadRequestException(code: String, message: String) :
    ApiException(HttpStatusCode.BadRequest, ApiError(code, message))

class UnauthorizedException(message: String = "Authentication is required.") :
    ApiException(HttpStatusCode.Unauthorized, ApiError("unauthorized", message))

class ForbiddenException(message: String = "You do not have permission for this action.") :
    ApiException(HttpStatusCode.Forbidden, ApiError("forbidden", message))

class NotFoundException(message: String = "The requested resource was not found.") :
    ApiException(HttpStatusCode.NotFound, ApiError("not_found", message))

class ConflictException(code: String, message: String) :
    ApiException(HttpStatusCode.Conflict, ApiError(code, message))

fun validateRegistration(email: String, password: String, displayName: String) {
    if (!email.contains('@') || email.length > 254) {
        throw BadRequestException("invalid_email", "Enter a valid email address.")
    }
    if (password.length !in 10..200) {
        throw BadRequestException("invalid_password", "Password must be between 10 and 200 characters.")
    }
    if (displayName.isBlank() || displayName.length > 80) {
        throw BadRequestException("invalid_display_name", "Display name must be between 1 and 80 characters.")
    }
}

fun validateProject(request: CreateSongProjectRequest) =
    validateProject(request.title, request.sections)

fun validateProject(request: SaveSongProjectRequest) =
    validateProject(request.title, request.sections)

private fun validateProject(title: String, sections: List<SongSectionDto>) {
    if (title.isBlank() || title.length > 120) {
        throw BadRequestException("invalid_title", "Project title must be between 1 and 120 characters.")
    }
    if (sections.size > 200) {
        throw BadRequestException("too_many_sections", "A project can contain at most 200 sections.")
    }
    if (sections.map { it.order }.sorted() != sections.indices.toList()) {
        throw BadRequestException(
            "invalid_section_order",
            "Section order values must be unique and contiguous, starting at zero.",
        )
    }
    if (sections.mapNotNull { it.id.takeIf(String::isNotBlank) }.distinct().size !=
        sections.count { it.id.isNotBlank() }
    ) {
        throw BadRequestException("duplicate_section_id", "Section IDs must be unique.")
    }
    sections.forEach { section ->
        if (section.label.isBlank() || section.label.length > 80) {
            throw BadRequestException("invalid_section_label", "Section labels must be 1 to 80 characters.")
        }
        if (section.root.isBlank() || section.root.length > 32) {
            throw BadRequestException("invalid_root", "Section roots must be 1 to 32 characters.")
        }
        if (section.scaleType.isBlank() || section.scaleType.length > 64) {
            throw BadRequestException("invalid_scale_type", "Scale types must be 1 to 64 characters.")
        }
        if ((section.notes?.length ?: 0) > 10_000) {
            throw BadRequestException("notes_too_long", "Section notes can contain at most 10,000 characters.")
        }
    }
}
