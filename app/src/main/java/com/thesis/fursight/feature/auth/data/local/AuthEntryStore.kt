package com.thesis.fursight.feature.auth.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thesis.fursight.feature.auth.domain.model.RememberedAccount
import com.thesis.fursight.feature.auth.domain.model.RememberedAccounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authEntryDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "auth_entry")

private object AuthEntryKeys {
    val INTRO_SEEN = booleanPreferencesKey("intro_seen")
    val ACCOUNTS_JSON = stringPreferencesKey("remembered_accounts_json")
}

/**
 * Non-secret first-launch state for the auth entry screens: whether the intro was
 * shown and which accounts to offer on the "Welcome back" picker. Never stores
 * tokens or passwords; the file sits in the backup-excluded app data domain.
 */
class AuthEntryStore(private val context: Context) {
    val introSeen: Flow<Boolean> = context.authEntryDataStore.data
        .map { it[AuthEntryKeys.INTRO_SEEN] ?: false }

    val accounts: Flow<List<RememberedAccount>> = context.authEntryDataStore.data
        .map { RememberedAccounts.decode(it[AuthEntryKeys.ACCOUNTS_JSON]) }

    suspend fun markIntroSeen() {
        context.authEntryDataStore.edit { it[AuthEntryKeys.INTRO_SEEN] = true }
    }

    suspend fun upsertAccount(account: RememberedAccount) {
        context.authEntryDataStore.edit { prefs ->
            val current = RememberedAccounts.decode(prefs[AuthEntryKeys.ACCOUNTS_JSON])
            prefs[AuthEntryKeys.ACCOUNTS_JSON] =
                RememberedAccounts.encode(RememberedAccounts.upsert(current, account))
        }
    }

    suspend fun removeAccount(userId: String) {
        context.authEntryDataStore.edit { prefs ->
            val current = RememberedAccounts.decode(prefs[AuthEntryKeys.ACCOUNTS_JSON])
            prefs[AuthEntryKeys.ACCOUNTS_JSON] =
                RememberedAccounts.encode(RememberedAccounts.remove(current, userId))
        }
    }
}
