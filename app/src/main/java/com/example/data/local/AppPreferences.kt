package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "al_hisabat_prefs")

data class UserSettings(
    val autoBackupEnabled: Boolean = true,
    val autoBackupRetentionCount: Int = 14, // 0 means keep all without deleting old backups
    val includeArchivedInGlobalSummary: Boolean = true,
    val lastAutoBackupDateKey: String? = null
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_RETENTION = intPreferencesKey("auto_backup_retention_count")
        val INCLUDE_ARCHIVED_GLOBAL = booleanPreferencesKey("include_archived_global")
        val LAST_AUTO_BACKUP_DATE = stringPreferencesKey("last_auto_backup_date")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            autoBackupRetentionCount = prefs[Keys.AUTO_BACKUP_RETENTION] ?: 14,
            includeArchivedInGlobalSummary = prefs[Keys.INCLUDE_ARCHIVED_GLOBAL] ?: true,
            lastAutoBackupDateKey = prefs[Keys.LAST_AUTO_BACKUP_DATE]
        )
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutoBackupRetentionCount(count: Int) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_RETENTION] = count }
    }

    suspend fun setIncludeArchivedInGlobalSummary(include: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_ARCHIVED_GLOBAL] = include }
    }

    suspend fun setLastAutoBackupDateKey(dateKey: String) {
        context.dataStore.edit { it[Keys.LAST_AUTO_BACKUP_DATE] = dateKey }
    }
}
