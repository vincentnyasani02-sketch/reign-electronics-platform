package com.reign.electronics.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reign_preferences")

@Singleton
class UserPreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    val authToken: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[Keys.AUTH_TOKEN] }

    val userEmail: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[Keys.USER_EMAIL] }

    val userName: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[Keys.USER_NAME] }

    suspend fun saveAuthSession(token: String, email: String, name: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUTH_TOKEN] = token
            preferences[Keys.USER_EMAIL] = email
            preferences[Keys.USER_NAME] = name
        }
    }

    suspend fun clearAuthSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(Keys.AUTH_TOKEN)
            preferences.remove(Keys.USER_EMAIL)
            preferences.remove(Keys.USER_NAME)
        }
    }
}
