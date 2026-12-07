package com.example.myapplication.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "breakdown_machine_session"
)

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_JSON = stringPreferencesKey("user_json")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
    }

    @Volatile
    var cachedAccessToken: String? = null
        private set

    @Volatile
    var cachedRefreshToken: String? = null
        private set

    @Volatile
    var cachedBaseUrl: String = BuildConfig.DEFAULT_BASE_URL
        private set

    @Volatile
    var baseUrlVersion: Int = 0
        private set

    val darkThemeFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: false
    }

    val serverBaseUrlFlow: Flow<String> = context.sessionDataStore.data.map { prefs ->
        normalizeBaseUrl(prefs[Keys.SERVER_BASE_URL])
    }

    suspend fun hydrate(): HydratedSession {
        val prefs = context.sessionDataStore.data.first()
        val access = prefs[Keys.ACCESS_TOKEN]
        val refresh = prefs[Keys.REFRESH_TOKEN]
        val user = prefs[Keys.USER_JSON]?.let { raw ->
            runCatching { json.decodeFromString<UserResponse>(raw) }.getOrNull()
        }
        val baseUrl = normalizeBaseUrl(prefs[Keys.SERVER_BASE_URL])

        cachedAccessToken = access
        cachedRefreshToken = refresh
        cachedBaseUrl = baseUrl
        baseUrlVersion++

        return HydratedSession(
            accessToken = access,
            refreshToken = refresh,
            user = user,
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            serverBaseUrl = baseUrl
        )
    }

    suspend fun saveAuthSession(
        accessToken: String,
        refreshToken: String?,
        user: UserResponse
    ) {
        cachedAccessToken = accessToken
        if (refreshToken != null) {
            cachedRefreshToken = refreshToken
        }
        val userJson = json.encodeToString(user)
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken != null) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            }
            prefs[Keys.USER_JSON] = userJson
        }
    }

    suspend fun saveUser(user: UserResponse) {
        val userJson = json.encodeToString(user)
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_JSON] = userJson
        }
    }

    suspend fun clearAuthSession() {
        cachedAccessToken = null
        cachedRefreshToken = null
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_JSON)
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setServerBaseUrl(rawUrl: String) {
        val normalized = normalizeBaseUrl(rawUrl)
        cachedBaseUrl = normalized
        baseUrlVersion++
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.SERVER_BASE_URL] = normalized
        }
    }

    fun normalizeBaseUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return BuildConfig.DEFAULT_BASE_URL
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val cleaned = withScheme.replace(Regex("/swagger(/index\\.html)?/?$", RegexOption.IGNORE_CASE), "")
        return if (cleaned.endsWith("/")) cleaned else "$cleaned/"
    }

    data class HydratedSession(
        val accessToken: String?,
        val refreshToken: String?,
        val user: UserResponse?,
        val darkTheme: Boolean,
        val serverBaseUrl: String
    )
}