package com.example.core.security

import com.example.core.model.Permission
import com.example.core.model.RoleCode

/**
 * Default-deny Role-Based Access Control matrix.
 * Enforced in Domain/Repository layers (not UI-only hiding).
 * P0-01: EXPORT_AGGREGATE_REPORTS and EXPORT_DETAILED_REPORTS are strictly separated.
 */
object RolePermissions {

    private val matrix: Map<RoleCode, Set<Permission>> = mapOf(
        RoleCode.OWNER_ADMIN to Permission.entries.toSet(),
        RoleCode.TREASURER to setOf(
            Permission.VIEW_FINANCE_AGGREGATE,
            Permission.VIEW_FINANCE_DETAIL,
            Permission.DRAFT_FINANCE,
            Permission.POST_FINANCE,
            Permission.REVERSE_FINANCE,
            Permission.RECONCILE_CASH,
            Permission.CLOSE_PERIOD,
            Permission.MANAGE_FUNDS_ACCOUNTS,
            Permission.COUNT_CASHBOX,
            Permission.MANAGE_CONTRIBUTIONS,
            Permission.VIEW_PEOPLE,
            Permission.MANAGE_PEOPLE,
            Permission.VIEW_COMMITTEE,
            Permission.VIEW_STAFF,
            Permission.MANAGE_STAFF_PAYROLL,
            Permission.VIEW_WORSHIP,
            Permission.VIEW_ASSETS_WAQF,
            Permission.EXPORT_AGGREGATE_REPORTS,
            Permission.EXPORT_DETAILED_REPORTS,
            Permission.VIEW_AUDIT_LOG
        ),
        RoleCode.PRESIDENT_SECRETARY to setOf(
            Permission.VIEW_FINANCE_AGGREGATE,
            Permission.VIEW_FINANCE_DETAIL,
            Permission.APPROVE_FINANCE,
            Permission.REVERSE_FINANCE,
            Permission.RECONCILE_CASH,
            Permission.CLOSE_PERIOD,
            Permission.VIEW_PEOPLE,
            Permission.MANAGE_PEOPLE,
            Permission.VIEW_COMMITTEE,
            Permission.MANAGE_COMMITTEE,
            Permission.VIEW_STAFF,
            Permission.MANAGE_STAFF_PAYROLL,
            Permission.VIEW_WORSHIP,
            Permission.EDIT_PRAYER_SCHEDULE,
            Permission.APPROVE_NOTICES,
            Permission.VIEW_ASSETS_WAQF,
            Permission.MANAGE_ASSETS_WAQF,
            Permission.VIEW_WELFARE,
            Permission.MANAGE_WELFARE,
            Permission.EXPORT_AGGREGATE_REPORTS,
            Permission.EXPORT_DETAILED_REPORTS,
            Permission.BACKUP_RESTORE,
            Permission.VIEW_AUDIT_LOG
        ),
        RoleCode.COMMITTEE_MEMBER to setOf(
            Permission.VIEW_FINANCE_AGGREGATE,
            Permission.VIEW_COMMITTEE,
            Permission.VIEW_WORSHIP,
            Permission.VIEW_ASSETS_WAQF,
            // P0-01: Committee members may export aggregate summaries ONLY — never row-level donor/detailed exports
            Permission.EXPORT_AGGREGATE_REPORTS
        ),
        RoleCode.IMAM_KHATIB to setOf(
            Permission.VIEW_WORSHIP,
            Permission.EDIT_PRAYER_SCHEDULE,
            Permission.APPROVE_NOTICES,
            Permission.VIEW_COMMITTEE,
            Permission.VIEW_PEOPLE
        ),
        RoleCode.MUAZZIN_COLLECTOR to setOf(
            Permission.VIEW_WORSHIP,
            Permission.COUNT_CASHBOX,
            Permission.DRAFT_FINANCE,
            Permission.VIEW_PEOPLE
        ),
        RoleCode.WELFARE_STAFF to setOf(
            Permission.VIEW_WORSHIP,
            Permission.VIEW_PEOPLE,
            Permission.VIEW_ASSETS_WAQF,
            Permission.MANAGE_ASSETS_WAQF,
            Permission.VIEW_WELFARE,
            Permission.MANAGE_WELFARE
        )
    )

    fun permissionsFor(role: RoleCode): Set<Permission> = matrix[role].orEmpty()

    fun hasPermission(role: RoleCode, permission: Permission): Boolean =
        permissionsFor(role).contains(permission)
}

class SecurityAuthorizationException(
    val missingPermission: Permission,
    message: String = "Permission denied: ${missingPermission.name}"
) : SecurityException(message)
