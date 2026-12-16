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
import org.json.JSONArray
import org.json.JSONObject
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

data class ListingDraft(
    val title: String = "",
    val description: String = "",
    val level1Category: String = "",
    val level2Category: String = "",
    val level3Category: String = "",
    val level4Category: String = "",
    val condition: String = "",
    val priceText: String = "",
    val priceType: String = "FIXED",
    val attributes: Map<String, String> = emptyMap(),
    val tagsCsv: String = "",
    val photoUrls: List<String> = emptyList(),
    val safeZoneName: String = "",
    val buyerProtectionEnabled: Boolean = true,
    val locationName: String = "",
    val currentStep: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hasContent: Boolean
        get() = title.isNotBlank() || description.isNotBlank() || priceText.isNotBlank() || photoUrls.isNotEmpty() || locationName.isNotBlank()
}

data class PersistedUserPrefs(
    val region: PersistedRegionPrefs = PersistedRegionPrefs(),
    val savedSearches: List<String> = emptyList(),
    val recentlyViewedIds: List<String> = emptyList(),
    val customQuickReplies: List<String> = emptyList(),
    val listingDraft: ListingDraft? = null
)

class UserPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.localTrustPrefsDataStore

    private object Keys {
        val COUNTRY_CODE = stringPreferencesKey("region_country_code")
        val STATE = stringPreferencesKey("region_state")
        val CITY = stringPreferencesKey("region_city")
        val LOCALITY = stringPreferencesKey("region_locality")
        val SAVED_SEARCHES = stringSetPreferencesKey("saved_searches")
        val RECENTLY_VIEWED_IDS = stringPreferencesKey("recently_viewed_ids_json")
        val CUSTOM_QUICK_REPLIES = stringPreferencesKey("custom_quick_replies_json")
        val LISTING_DRAFT = stringPreferencesKey("listing_draft_json")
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
                    .sorted(),
                recentlyViewedIds = decodeStringList(prefs[Keys.RECENTLY_VIEWED_IDS]),
                customQuickReplies = decodeStringList(prefs[Keys.CUSTOM_QUICK_REPLIES]),
                listingDraft = decodeListingDraft(prefs[Keys.LISTING_DRAFT])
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

    suspend fun recordRecentlyViewed(listingId: String) {
        val clean = listingId.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENTLY_VIEWED_IDS]).toMutableList()
            current.remove(clean)
            current.add(0, clean)
            prefs[Keys.RECENTLY_VIEWED_IDS] = JSONArray(current.take(20)).toString()
        }
    }

    suspend fun saveListingDraft(draft: ListingDraft) {
        dataStore.edit { prefs ->
            prefs[Keys.LISTING_DRAFT] = encodeListingDraft(draft)
        }
    }

    suspend fun clearListingDraft() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.LISTING_DRAFT)
        }
    }

    suspend fun addCustomQuickReply(template: String) {
        val clean = template.trim().replace("\n", " ").take(140)
        if (clean.length < 3) return
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.CUSTOM_QUICK_REPLIES]).toMutableList()
            current.removeAll { it.equals(clean, ignoreCase = true) }
            current.add(0, clean)
            prefs[Keys.CUSTOM_QUICK_REPLIES] = JSONArray(current.take(8)).toString()
        }
    }

    suspend fun removeCustomQuickReply(template: String) {
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.CUSTOM_QUICK_REPLIES]).toMutableList()
            current.removeAll { it.equals(template.trim(), ignoreCase = true) }
            prefs[Keys.CUSTOM_QUICK_REPLIES] = JSONArray(current).toString()
        }
    }

    suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeListingDraft(draft: ListingDraft): String {
        val attrsJson = JSONObject()
        draft.attributes.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) attrsJson.put(k, v) }
        return JSONObject().apply {
            put("title", draft.title)
            put("description", draft.description)
            put("l1", draft.level1Category)
            put("l2", draft.level2Category)
            put("l3", draft.level3Category)
            put("l4", draft.level4Category)
            put("condition", draft.condition)
            put("priceText", draft.priceText)
            put("priceType", draft.priceType)
            put("attributes", attrsJson)
            put("tagsCsv", draft.tagsCsv)
            put("photoUrls", JSONArray(draft.photoUrls))
            put("safeZoneName", draft.safeZoneName)
            put("buyerProtectionEnabled", draft.buyerProtectionEnabled)
            put("locationName", draft.locationName)
            put("currentStep", draft.currentStep)
            put("updatedAtMillis", draft.updatedAtMillis)
        }.toString()
    }

    private fun decodeListingDraft(raw: String?): ListingDraft? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val attrsObj = obj.optJSONObject("attributes")
            val attrs = buildMap {
                if (attrsObj != null) {
                    val keys = attrsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = attrsObj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
            }
            val photosArr = obj.optJSONArray("photoUrls")
            val photos = if (photosArr != null) {
                List(photosArr.length()) { idx -> photosArr.optString(idx) }.filter { it.isNotBlank() }
            } else emptyList()
            ListingDraft(
                title = obj.optString("title"),
                description = obj.optString("description"),
                level1Category = obj.optString("l1"),
                level2Category = obj.optString("l2"),
                level3Category = obj.optString("l3"),
                level4Category = obj.optString("l4"),
                condition = obj.optString("condition"),
                priceText = obj.optString("priceText"),
                priceType = obj.optString("priceType", "FIXED"),
                attributes = attrs,
                tagsCsv = obj.optString("tagsCsv"),
                photoUrls = photos,
                safeZoneName = obj.optString("safeZoneName"),
                buyerProtectionEnabled = obj.optBoolean("buyerProtectionEnabled", true),
                locationName = obj.optString("locationName"),
                currentStep = obj.optInt("currentStep", 0).coerceIn(0, 4),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            ).takeIf { it.hasContent }
        }.getOrNull()
    }
}
