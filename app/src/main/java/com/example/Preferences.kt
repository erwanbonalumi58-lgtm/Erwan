package com.example

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object UserPreferences {
    val USERNAME = stringPreferencesKey("username")
}

suspend fun Context.saveUsername(username: String) {
    dataStore.edit { preferences ->
        preferences[UserPreferences.USERNAME] = username
    }
}

fun Context.getUsername(): Flow<String?> {
    return dataStore.data.map { preferences ->
        preferences[UserPreferences.USERNAME]
    }
}
