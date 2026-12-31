package com.example.core

import android.content.Context
import com.example.core.backup.BackupService
import com.example.core.data.PreferencesRepository
import com.example.core.database.MihrabDatabase
import com.example.core.domain.AccountingService
import com.example.core.domain.AuthAndSetupService
import com.example.core.domain.ContributionService
import com.example.core.domain.OperationsService
import com.example.core.model.MosqueClock
import com.example.core.model.SystemMosqueClock
import com.example.core.reporting.ReportExporter
import com.example.core.reporting.ReportService
import com.example.core.security.SessionManager

/**
 * Lightweight manual DI container (zero annotation-processing bloat).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: MosqueClock = SystemMosqueClock()
    val database: MihrabDatabase by lazy { MihrabDatabase.create(appContext) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val sessionManager: SessionManager by lazy { SessionManager() }

    val authAndSetup: AuthAndSetupService by lazy {
        AuthAndSetupService(database, sessionManager, preferences, clock)
    }
    val accounting: AccountingService by lazy {
        AccountingService(database, sessionManager, preferences, clock)
    }
    val contributions: ContributionService by lazy {
        ContributionService(database, accounting, sessionManager, preferences, clock)
    }
    val operations: OperationsService by lazy {
        OperationsService(database, accounting, sessionManager, preferences, clock)
    }
    val backup: BackupService by lazy {
        BackupService(database, sessionManager, preferences, clock)
    }
    val reportExporter: ReportExporter by lazy {
        ReportExporter(appContext, clock)
    }
    val reportService: ReportService by lazy {
        ReportService(database, sessionManager, reportExporter, clock)
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}
