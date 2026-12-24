package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.Vertical
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quickiDataStore: DataStore<Preferences> by preferencesDataStore(name = "quicki_prefs")

class QuickiPrefsDataStore(context: Context) {
    private val dataStore = context.applicationContext.quickiDataStore

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val LAST_VERTICAL = stringPreferencesKey("last_vertical")
        val VERIFIED_PHONE = stringPreferencesKey("verified_phone")
        val PENDING_SIGNUP_NAME = stringPreferencesKey("pending_signup_name")
        val MOBILE_SESSION_ACTIVE = booleanPreferencesKey("mobile_session_active")
    }

    val onboardingDone: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val recentSearches: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    val lastVertical: Flow<Vertical> = dataStore.data.map { prefs ->
        safeEnum(prefs[Keys.LAST_VERTICAL], Vertical.FOOD)
    }

    val verifiedPhone: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.VERIFIED_PHONE].orEmpty()
    }

    val pendingSignUpName: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.PENDING_SIGNUP_NAME].orEmpty()
    }

    val mobileSessionActive: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.MOBILE_SESSION_ACTIVE] ?: false
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLastVertical(vertical: Vertical) {
        dataStore.edit { it[Keys.LAST_VERTICAL] = vertical.name }
    }

    suspend fun startMobileSession(phone: String, name: String) {
        val cleanPhone = phone.filter { it.isDigit() }.take(10)
        val cleanName = name.trim().take(80)
        dataStore.edit { prefs ->
            prefs[Keys.VERIFIED_PHONE] = cleanPhone
            if (cleanName.isNotBlank()) {
                prefs[Keys.PENDING_SIGNUP_NAME] = cleanName
            }
            prefs[Keys.MOBILE_SESSION_ACTIVE] = true
        }
    }

    suspend fun clearVerifiedMobile() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.VERIFIED_PHONE)
            prefs.remove(Keys.PENDING_SIGNUP_NAME)
            prefs[Keys.MOBILE_SESSION_ACTIVE] = false
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }
}
