package com.example.core.security

import com.example.core.model.Permission
import com.example.core.model.RoleCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveSession(
    val userId: String,
    val mosqueId: String,
    val displayName: String,
    val username: String,
    val role: RoleCode,
    val designationLabel: String,
    val authenticatedAtMillis: Long
) {
    fun has(permission: Permission): Boolean = RolePermissions.hasPermission(role, permission)

    fun require(permission: Permission) {
        if (!has(permission)) {
            throw SecurityAuthorizationException(permission)
        }
    }
}

/**
 * In-memory authenticated session holder.
 * Starts locked (null) on every cold boot, restore, or manual lock — never silently selects first user.
 */
class SessionManager {
    private val _session = MutableStateFlow<ActiveSession?>(null)
    val session: StateFlow<ActiveSession?> = _session.asStateFlow()

    fun current(): ActiveSession? = _session.value

    fun requireActive(): ActiveSession =
        _session.value ?: throw SecurityException("Session locked. Authentication required.")

    fun setAuthenticated(session: ActiveSession) {
        _session.value = session
    }

    fun lock() {
        _session.value = null
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 60_000L
    }
}
