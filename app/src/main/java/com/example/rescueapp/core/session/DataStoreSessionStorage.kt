package com.example.rescueapp.core.session

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore by preferencesDataStore(name = "session")

/** Lưu phiên bằng DataStore Preferences (không dùng SharedPreferences). */
@Singleton
class DataStoreSessionStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) : SessionStorage {

    override suspend fun read(): Session? {
        val prefs = context.sessionDataStore.data.first()
        val token = prefs[TOKEN] ?: return null
        val role = prefs[ROLE]?.let { runCatching { Role.valueOf(it) }.getOrNull() } ?: return null
        return Session(
            token = token,
            userId = prefs[USER_ID] ?: return null,
            role = role,
            fullName = prefs[FULL_NAME].orEmpty(),
            phone = prefs[PHONE].orEmpty(),
            companyStatus = prefs[COMPANY_STATUS]?.let { runCatching { CompanyStatus.valueOf(it) }.getOrNull() },
            companyStatusNote = prefs[COMPANY_STATUS_NOTE],
        )
    }

    override suspend fun write(session: Session) {
        context.sessionDataStore.edit { prefs ->
            prefs[TOKEN] = session.token
            prefs[USER_ID] = session.userId
            prefs[ROLE] = session.role.name
            prefs[FULL_NAME] = session.fullName
            prefs[PHONE] = session.phone
            prefs.setOrRemove(COMPANY_STATUS, session.companyStatus?.name)
            prefs.setOrRemove(COMPANY_STATUS_NOTE, session.companyStatusNote)
        }
    }

    override suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: Preferences.Key<String>, value: String?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private companion object {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = longPreferencesKey("user_id")
        val ROLE = stringPreferencesKey("role")
        val FULL_NAME = stringPreferencesKey("full_name")
        val PHONE = stringPreferencesKey("phone")
        val COMPANY_STATUS = stringPreferencesKey("company_status")
        val COMPANY_STATUS_NOTE = stringPreferencesKey("company_status_note")
    }
}
