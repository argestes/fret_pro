package com.fretpro.server

import at.favre.lib.crypto.bcrypt.BCrypt
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import com.fretpro.shared.SystemRole

data class UserPrincipal(
    val id: String,
    val email: String,
    val displayName: String,
    val systemRole: SystemRole,
)

class SecurityService(
    private val clock: Clock = Clock.systemUTC(),
    private val random: SecureRandom = SecureRandom(),
) {
    fun hashPassword(password: String): String =
        BCrypt.withDefaults().hashToString(12, password.toCharArray())

    fun verifyPassword(password: String, passwordHash: String): Boolean =
        BCrypt.verifyer().verify(password.toCharArray(), passwordHash).verified

    fun newToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hashToken(token: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun sessionExpiry(): Instant = clock.instant().plus(Duration.ofDays(30))

    fun invitationExpiry(): Instant = clock.instant().plus(Duration.ofDays(7))

    fun now(): Instant = clock.instant()
}
