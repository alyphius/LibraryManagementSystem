
package com.workineh.librarymanagement.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.workineh.librarymanagement.data.model.AuthData
import com.workineh.librarymanagement.data.model.SessionData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(
    name = "lms_session"
)

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val data: SessionData) : SessionState
}

/**
 * Persists login session, remembered email and theme.
 */
class SessionManager(
    private val context: Context
) {

    private object K {
        val TOKEN = stringPreferencesKey("token")
        val ROLE = stringPreferencesKey("role")
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val USER_ID = intPreferencesKey("user_id")
        val MEMBER_ID = intPreferencesKey("member_id")
        val REMEMBERED_EMAIL = stringPreferencesKey("remembered_email")
        val THEME = stringPreferencesKey("theme")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo")
    }

    @Volatile
    var cachedToken: String? = null
        private set

    val unauthorizedEvents = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1
    )

    val state: Flow<SessionState> =
        context.dataStore.data.map { preferences ->

            val token = preferences[K.TOKEN]
            cachedToken = token

            if (token.isNullOrBlank()) {
                SessionState.LoggedOut
            } else {
                SessionState.LoggedIn(
                    SessionData(
                        token = token,
                        role = preferences[K.ROLE] ?: "member",
                        name = preferences[K.NAME] ?: "",
                        email = preferences[K.EMAIL] ?: "",
                        userId = preferences[K.USER_ID] ?: 0,
                        memberId = preferences[K.MEMBER_ID] ?: 0,
                        profilePhoto = preferences[K.PROFILE_PHOTO]
                    )
                )
            }
        }

    val rememberedEmail: Flow<String> =
        context.dataStore.data.map {
            it[K.REMEMBERED_EMAIL] ?: ""
        }

    val themeMode: Flow<String> =
        context.dataStore.data.map {
            it[K.THEME] ?: "system"
        }

    /**
     * Save a new login session.
     *
     * If a different user logs in, remove the previous
     * user's profile photo to prevent showing the wrong photo.
     */
    suspend fun save(
        auth: AuthData,
        remember: Boolean,
        email: String
    ) {
        cachedToken = auth.token

        context.dataStore.edit { preferences ->

            val previousUserId = preferences[K.USER_ID]

            if (previousUserId != auth.user.id) {
                preferences.remove(K.PROFILE_PHOTO)
            }

            preferences[K.TOKEN] = auth.token
            preferences[K.ROLE] = auth.user.role
            preferences[K.NAME] = auth.user.fullName
            preferences[K.EMAIL] = auth.user.email
            preferences[K.USER_ID] = auth.user.id
            preferences[K.MEMBER_ID] = auth.user.memberId ?: 0

            if (remember) {
                preferences[K.REMEMBERED_EMAIL] = email
            } else {
                preferences.remove(K.REMEMBERED_EMAIL)
            }
        }
    }

    /**
     * Update the current user's profile photo.
     */
    suspend fun updateProfilePhoto(photo: String?) {
        context.dataStore.edit { preferences ->

            if (photo.isNullOrBlank()) {
                preferences.remove(K.PROFILE_PHOTO)
            } else {
                preferences[K.PROFILE_PHOTO] = photo
            }
        }
    }

    suspend fun updateName(name: String) {
        context.dataStore.edit {
            it[K.NAME] = name
        }
    }

    suspend fun setTheme(mode: String) {
        context.dataStore.edit {
            it[K.THEME] = mode
        }
    }

    /**
     * Clear the logged-in user's information.
     *
     * Keep remembered email and theme settings.
     */
    suspend fun clear() {
        cachedToken = null

        context.dataStore.edit { preferences ->

            preferences.remove(K.TOKEN)
            preferences.remove(K.ROLE)
            preferences.remove(K.NAME)
            preferences.remove(K.EMAIL)
            preferences.remove(K.USER_ID)
            preferences.remove(K.MEMBER_ID)

            // Important: remove the previous user's photo.
            preferences.remove(K.PROFILE_PHOTO)
        }
    }

    fun onUnauthorized() {
        cachedToken = null
        unauthorizedEvents.tryEmit(Unit)
    }
}
