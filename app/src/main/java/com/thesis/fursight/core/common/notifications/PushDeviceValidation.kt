package com.thesis.fursight.core.common.notifications

fun isValidFcmToken(token: String): Boolean {
    if (token.length !in MIN_TOKEN_LENGTH..MAX_TOKEN_LENGTH) return false
    if (token != token.trim()) return false
    return !token.any { it.isWhitespace() }
}

fun sanitizeAppVersion(version: String?): String? {
    val trimmed = version?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed.length > MAX_APP_VERSION_LENGTH) return null
    return trimmed
}

private const val MIN_TOKEN_LENGTH = 32
private const val MAX_TOKEN_LENGTH = 4096
private const val MAX_APP_VERSION_LENGTH = 50