package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.localTrustPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "localtrust_user_prefs"
)

data class PersistedRegionPrefs(
    val countryCode: String? = null,
    val state: String? = null,
    val city: String? = null,
    val locality: String? = null
)

data class PersistedUserPrefs(
    val region: PersistedRegionPrefs = PersistedRegionPrefs(),
    val savedSearches: List<String> = emptyList()
)

class UserPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.localTrustPrefsDataStore

    private object Keys {
        val COUNTRY_CODE = stringPreferencesKey("region_country_code")
        val STATE = stringPreferencesKey("region_state")
        val CITY = stringPreferencesKey("region_city")
        val LOCALITY = stringPreferencesKey("region_locality")
        val SAVED_SEARCHES = stringSetPreferencesKey("saved_searches")
    }

    val preferencesFlow: Flow<PersistedUserPrefs> = dataStore.data
        .catch { err ->
            if (err is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw err
            }
        }
        .map { prefs ->
            PersistedUserPrefs(
                region = PersistedRegionPrefs(
                    countryCode = prefs[Keys.COUNTRY_CODE]?.takeIf { it.isNotBlank() },
                    state = prefs[Keys.STATE]?.takeIf { it.isNotBlank() },
                    city = prefs[Keys.CITY]?.takeIf { it.isNotBlank() },
                    locality = prefs[Keys.LOCALITY]?.takeIf { it.isNotBlank() }
                ),
                savedSearches = prefs[Keys.SAVED_SEARCHES]
                    .orEmpty()
                    .filter { it.isNotBlank() }
                    .sorted()
            )
        }

    suspend fun saveRegionFilter(
        countryCode: String?,
        state: String?,
        city: String?,
        locality: String?
    ) {
        dataStore.edit { prefs ->
            if (countryCode.isNullOrBlank()) prefs.remove(Keys.COUNTRY_CODE)
            else prefs[Keys.COUNTRY_CODE] = countryCode

            if (state.isNullOrBlank()) prefs.remove(Keys.STATE)
            else prefs[Keys.STATE] = state

            if (city.isNullOrBlank()) prefs.remove(Keys.CITY)
            else prefs[Keys.CITY] = city

            if (locality.isNullOrBlank()) prefs.remove(Keys.LOCALITY)
            else prefs[Keys.LOCALITY] = locality
        }
    }

    suspend fun saveSearchQuery(query: String) {
        val clean = query.trim().take(60)
        if (clean.length < 2) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SEARCHES].orEmpty().toMutableSet()
            if (current.size >= 8) {
                current.remove(current.first())
            }
            current.add(clean)
            prefs[Keys.SAVED_SEARCHES] = current
        }
    }

    suspend fun removeSavedSearch(query: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SEARCHES].orEmpty().toMutableSet()
            current.remove(query)
            prefs[Keys.SAVED_SEARCHES] = current
        }
    }

    suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
