package io.burba.betapass

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class UserSession(val sessionId: String, val profileId: String, val cookies: Map<String, String> = emptyMap()) {
    init {
        require(profileId.isNotBlank())
    }
}

class SessionStore(private val context: Context) {
    private val sessionIdKey = stringPreferencesKey("session_id")
    private val profileIdKey = stringPreferencesKey("profile_id")
    private val cookiesKey = stringPreferencesKey("cookies")
    private val qrCodeKey = stringPreferencesKey("qr_code")
    private val proximityEnabledKey = androidx.datastore.preferences.core.booleanPreferencesKey("proximity_enabled")

    val everything = context.dataStore.data.onEach { preferences ->
        Log.d("SessionStore", "Preferences: ${preferences.asMap()}")
    }
    val userSession: Flow<UserSession?> = everything
        .map { preferences ->
            val sessionId = preferences[sessionIdKey]
            val profileId = preferences[profileIdKey]
            val cookiesString = preferences[cookiesKey]
            if (profileId == null) {
                null
            } else {
                val cookies = cookiesString?.split("; ")
                    ?.filter { it.contains("=") }
                    ?.associate {
                        val (key, value) = it.split("=", limit = 2)
                        key to value
                    } ?: emptyMap()
                UserSession(
                    sessionId = sessionId ?: cookies["rphq_session"] ?: "",
                    profileId = profileId,
                    cookies = cookies
                )
            }
        }

    val qrCode: Flow<String?> = everything
        .map { preferences -> preferences[qrCodeKey] }

    val proximityEnabled: Flow<Boolean> = everything
        .map { preferences -> preferences[proximityEnabledKey] ?: false }

    suspend fun save(userSession: UserSession) {
        context.dataStore.edit { preferences ->
            preferences[sessionIdKey] = userSession.sessionId
            preferences[profileIdKey] = userSession.profileId
            preferences[cookiesKey] = userSession.cookies.map { "${it.key}=${it.value}" }.joinToString("; ")
        }
    }

    suspend fun saveCookies(cookies: Map<String, String>) {
        context.dataStore.edit { preferences ->
            val existingCookiesString = preferences[cookiesKey]
            val existingCookies = existingCookiesString?.split("; ")
                ?.filter { it.contains("=") }
                ?.associate {
                    val (key, value) = it.split("=", limit = 2)
                    key to value
                } ?: emptyMap()
            
            val mergedCookies = existingCookies + cookies
            preferences[cookiesKey] = mergedCookies.map { "${it.key}=${it.value}" }.joinToString("; ")
            mergedCookies["rphq_session"]?.let { preferences[sessionIdKey] = it }
        }
    }

    suspend fun saveQrCode(qrCode: String, newSessionId: String? = null, cookies: Map<String, String> = emptyMap()) {
        context.dataStore.edit { preferences ->
            preferences[qrCodeKey] = qrCode
            if (newSessionId != null) {
                preferences[sessionIdKey] = newSessionId
            }
            if (cookies.isNotEmpty()) {
                val existingCookiesString = preferences[cookiesKey]
                val existingCookies = existingCookiesString?.split("; ")
                    ?.filter { it.contains("=") }
                    ?.associate {
                        val (key, value) = it.split("=", limit = 2)
                        key to value
                    } ?: emptyMap()

                val mergedCookies = existingCookies + cookies
                preferences[cookiesKey] = mergedCookies.map { "${it.key}=${it.value}" }.joinToString("; ")
            }
        }
    }

    suspend fun setProximityEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[proximityEnabledKey] = enabled
        }
    }

    suspend fun clear() {
        context.dataStore.edit { preferences ->
            preferences.remove(sessionIdKey)
            preferences.remove(profileIdKey)
            preferences.remove(cookiesKey)
            preferences.remove(qrCodeKey)
        }
    }
}
