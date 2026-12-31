package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mihrabPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mihrab_ui_prefs")

/**
 * Presentation & operational metadata preferences ONLY.
 * Never stores balances, credentials, or permissions (all authoritative state lives in Room SQLite).
 */
data class UiPreferences(
    val language: AppLanguage = AppLanguage.BANGLA,
    val useBanglaDigits: Boolean = true,
    val easyMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastLocalCommitMillis: Long = 0L,
    val lastExportedBackupMillis: Long = 0L,
    val lastVerifiedBackupMillis: Long = 0L,
    val lastBackupFileName: String = ""
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val BANGLA_DIGITS = booleanPreferencesKey("bangla_digits")
        val EASY_MODE = booleanPreferencesKey("easy_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_LOCAL_COMMIT = longPreferencesKey("last_local_commit_ms")
        val LAST_EXPORTED_BACKUP = longPreferencesKey("last_exported_backup_ms")
        val LAST_VERIFIED_BACKUP = longPreferencesKey("last_verified_backup_ms")
        val LAST_BACKUP_FILE = stringPreferencesKey("last_backup_file_name")
    }

    val preferences: Flow<UiPreferences> = context.mihrabPrefsDataStore.data
        .catch { cause ->
            if (cause is IOException) {
                emit(emptyPreferences())
            } else {
                throw cause
            }
        }
        .map { prefs ->
            UiPreferences(
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                useBanglaDigits = prefs[Keys.BANGLA_DIGITS] ?: true,
                easyMode = prefs[Keys.EASY_MODE] ?: false,
                themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
                lastLocalCommitMillis = prefs[Keys.LAST_LOCAL_COMMIT] ?: 0L,
                lastExportedBackupMillis = prefs[Keys.LAST_EXPORTED_BACKUP] ?: 0L,
                lastVerifiedBackupMillis = prefs[Keys.LAST_VERIFIED_BACKUP] ?: 0L,
                lastBackupFileName = prefs[Keys.LAST_BACKUP_FILE] ?: ""
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.mihrabPrefsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setBanglaDigits(enabled: Boolean) {
        context.mihrabPrefsDataStore.edit { it[Keys.BANGLA_DIGITS] = enabled }
    }

    suspend fun setEasyMode(enabled: Boolean) {
        context.mihrabPrefsDataStore.edit { it[Keys.EASY_MODE] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.mihrabPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun recordLocalCommit(nowMillis: Long) {
        context.mihrabPrefsDataStore.edit { it[Keys.LAST_LOCAL_COMMIT] = nowMillis }
    }

    suspend fun recordBackupExported(nowMillis: Long, fileName: String) {
        context.mihrabPrefsDataStore.edit {
            it[Keys.LAST_EXPORTED_BACKUP] = nowMillis
            it[Keys.LAST_BACKUP_FILE] = fileName
        }
    }

    suspend fun recordBackupVerified(nowMillis: Long, fileName: String) {
        context.mihrabPrefsDataStore.edit {
            it[Keys.LAST_VERIFIED_BACKUP] = nowMillis
            it[Keys.LAST_BACKUP_FILE] = fileName
        }
    }
}
