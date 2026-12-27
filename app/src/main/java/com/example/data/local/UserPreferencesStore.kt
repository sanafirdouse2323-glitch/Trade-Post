package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EuComplianceContent
import com.example.model.NotificationPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.localTrustPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "localtrust_user_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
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

data class EuConsentPrefs(
    val analyticsEnabled: Boolean = false,
    val marketingCookiesEnabled: Boolean = false,
    val personalizedRecommendationsEnabled: Boolean = true,
    val doNotSellOrShareOptOut: Boolean = false,
    val acknowledgedPolicyVersion: String = "",
    val acknowledgedJurisdiction: String = "",
    val acknowledgedAtMillis: Long = 0L,
    val selectedComplianceCountry: String = ""
) {
    val isCurrentPolicyAcknowledged: Boolean
        get() = acknowledgedPolicyVersion == EuComplianceContent.POLICY_VERSION && acknowledgedAtMillis > 0L
}

data class PersistedUserPrefs(
    val region: PersistedRegionPrefs = PersistedRegionPrefs(),
    val savedSearches: List<String> = emptyList(),
    val recentlyViewedIds: List<String> = emptyList(),
    val customQuickReplies: List<String> = emptyList(),
    val listingDraft: ListingDraft? = null,
    val euConsent: EuConsentPrefs = EuConsentPrefs(),
    val followedSellerIds: Set<String> = emptySet(),
    val hasSeenOnboarding: Boolean = false,
    val themeModeName: String = "SYSTEM",
    val reducedMotion: Boolean = false,
    val lastSeenNotificationsAtMillis: Long = 0L,
    val dynamicColorEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val discoverLayoutModeName: String = "LIST",
    val cardDensityName: String = "COZY",
    val distanceUnitName: String = "AUTO",
    val defaultSortOptionName: String = "FEATURED_FIRST",
    val defaultRadiusKm: Long = 0L,
    val dataSaverEnabled: Boolean = false,
    val notifications: NotificationPrefs = NotificationPrefs()
)

class UserPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.localTrustPrefsDataStore

    private object Keys {
        val COUNTRY_CODE = stringPreferencesKey("region_country_code")
        val STATE = stringPreferencesKey("region_state")
        val CITY = stringPreferencesKey("region_city")
        val LOCALITY = stringPreferencesKey("region_locality")
        val SAVED_SEARCHES = stringSetPreferencesKey("saved_searches")
        val SAVED_SEARCHES_JSON = stringPreferencesKey("saved_searches_json")
        val RECENTLY_VIEWED_IDS = stringPreferencesKey("recently_viewed_ids_json")
        val CUSTOM_QUICK_REPLIES = stringPreferencesKey("custom_quick_replies_json")
        val LISTING_DRAFT = stringPreferencesKey("listing_draft_json")
        val EU_ANALYTICS_ENABLED = booleanPreferencesKey("eu_analytics_enabled")
        val EU_MARKETING_COOKIES = booleanPreferencesKey("eu_marketing_cookies")
        val EU_PERSONALIZED_RANKING = booleanPreferencesKey("eu_personalized_ranking")
        val EU_DO_NOT_SELL_OPT_OUT = booleanPreferencesKey("eu_do_not_sell_opt_out")
        val EU_POLICY_VERSION = stringPreferencesKey("eu_policy_version")
        val EU_POLICY_JURISDICTION = stringPreferencesKey("eu_policy_jurisdiction")
        val EU_POLICY_ACK_MILLIS = longPreferencesKey("eu_policy_ack_millis")
        val COMPLIANCE_COUNTRY_OVERRIDE = stringPreferencesKey("compliance_country_override")
        val FOLLOWED_SELLER_IDS = stringSetPreferencesKey("followed_seller_ids")
        val FOLLOWED_SELLER_IDS_JSON = stringPreferencesKey("followed_seller_ids_json")
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LAST_SEEN_NOTIFICATIONS_MILLIS = longPreferencesKey("last_seen_notifications_millis")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DISCOVER_LAYOUT_MODE = stringPreferencesKey("discover_layout_mode")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val DEFAULT_SORT_OPTION = stringPreferencesKey("default_sort_option")
        val DEFAULT_RADIUS_KM = longPreferencesKey("default_radius_km")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val NOTIF_MESSAGES = booleanPreferencesKey("notif_messages_enabled")
        val NOTIF_OFFERS = booleanPreferencesKey("notif_offers_enabled")
        val NOTIF_PRICE_DROPS = booleanPreferencesKey("notif_price_drops_enabled")
        val NOTIF_FOLLOWED_SELLERS = booleanPreferencesKey("notif_followed_sellers_enabled")
        val NOTIF_MEETUP_REMINDERS = booleanPreferencesKey("notif_meetup_reminders_enabled")
        val NOTIF_LISTING_EXPIRY = booleanPreferencesKey("notif_listing_expiry_enabled")
        val NOTIF_QUIET_ENABLED = booleanPreferencesKey("notif_quiet_hours_enabled")
        val NOTIF_QUIET_START = longPreferencesKey("notif_quiet_start_hour")
        val NOTIF_QUIET_END = longPreferencesKey("notif_quiet_end_hour")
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
                savedSearches = prefs[Keys.SAVED_SEARCHES_JSON]
                    ?.let(::decodeStringList)
                    ?: prefs[Keys.SAVED_SEARCHES]
                        .orEmpty()
                        .filter { it.isNotBlank() }
                        .sorted(),
                recentlyViewedIds = decodeStringList(prefs[Keys.RECENTLY_VIEWED_IDS]),
                customQuickReplies = decodeStringList(prefs[Keys.CUSTOM_QUICK_REPLIES]),
                listingDraft = decodeListingDraft(prefs[Keys.LISTING_DRAFT]),
                euConsent = EuConsentPrefs(
                    analyticsEnabled = prefs[Keys.EU_ANALYTICS_ENABLED] ?: false,
                    marketingCookiesEnabled = prefs[Keys.EU_MARKETING_COOKIES] ?: false,
                    personalizedRecommendationsEnabled = prefs[Keys.EU_PERSONALIZED_RANKING] ?: true,
                    doNotSellOrShareOptOut = prefs[Keys.EU_DO_NOT_SELL_OPT_OUT] ?: false,
                    acknowledgedPolicyVersion = prefs[Keys.EU_POLICY_VERSION].orEmpty(),
                    acknowledgedJurisdiction = prefs[Keys.EU_POLICY_JURISDICTION].orEmpty(),
                    acknowledgedAtMillis = prefs[Keys.EU_POLICY_ACK_MILLIS] ?: 0L,
                    selectedComplianceCountry = prefs[Keys.COMPLIANCE_COUNTRY_OVERRIDE].orEmpty()
                ),
                followedSellerIds = (prefs[Keys.FOLLOWED_SELLER_IDS_JSON]
                    ?.let(::decodeStringList)
                    ?: prefs[Keys.FOLLOWED_SELLER_IDS].orEmpty().toList())
                    .filter { it.isNotBlank() }
                    .toSet(),
                hasSeenOnboarding = prefs[Keys.HAS_SEEN_ONBOARDING] ?: false,
                themeModeName = prefs[Keys.THEME_MODE]?.takeIf { it.isNotBlank() } ?: "SYSTEM",
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                lastSeenNotificationsAtMillis = prefs[Keys.LAST_SEEN_NOTIFICATIONS_MILLIS] ?: 0L,
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                discoverLayoutModeName = prefs[Keys.DISCOVER_LAYOUT_MODE]?.takeIf { it.isNotBlank() } ?: "LIST",
                cardDensityName = prefs[Keys.CARD_DENSITY]?.takeIf { it.isNotBlank() } ?: "COZY",
                distanceUnitName = prefs[Keys.DISTANCE_UNIT]?.takeIf { it.isNotBlank() } ?: "AUTO",
                defaultSortOptionName = prefs[Keys.DEFAULT_SORT_OPTION]?.takeIf { it.isNotBlank() } ?: "FEATURED_FIRST",
                defaultRadiusKm = (prefs[Keys.DEFAULT_RADIUS_KM] ?: 0L).coerceIn(0L, 80L),
                dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: false,
                notifications = NotificationPrefs(
                    messagesEnabled = prefs[Keys.NOTIF_MESSAGES] ?: true,
                    offersEnabled = prefs[Keys.NOTIF_OFFERS] ?: true,
                    priceDropsEnabled = prefs[Keys.NOTIF_PRICE_DROPS] ?: true,
                    followedSellersEnabled = prefs[Keys.NOTIF_FOLLOWED_SELLERS] ?: true,
                    meetupRemindersEnabled = prefs[Keys.NOTIF_MEETUP_REMINDERS] ?: true,
                    listingExpiryEnabled = prefs[Keys.NOTIF_LISTING_EXPIRY] ?: true,
                    quietHoursEnabled = prefs[Keys.NOTIF_QUIET_ENABLED] ?: false,
                    quietStartHour = (prefs[Keys.NOTIF_QUIET_START] ?: 22L).toInt().coerceIn(0, 23),
                    quietEndHour = (prefs[Keys.NOTIF_QUIET_END] ?: 8L).toInt().coerceIn(0, 23)
                )
            )
        }
        .distinctUntilChanged()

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
            val current = (prefs[Keys.SAVED_SEARCHES_JSON]
                ?.let(::decodeStringList)
                ?: prefs[Keys.SAVED_SEARCHES].orEmpty().filter { it.isNotBlank() })
                .toMutableList()
            current.removeAll { it.equals(clean, ignoreCase = true) }
            current.add(0, clean)
            prefs[Keys.SAVED_SEARCHES_JSON] = JSONArray(current.take(8)).toString()
            prefs.remove(Keys.SAVED_SEARCHES)
        }
    }

    suspend fun removeSavedSearch(query: String) {
        val clean = query.trim()
        dataStore.edit { prefs ->
            val current = (prefs[Keys.SAVED_SEARCHES_JSON]
                ?.let(::decodeStringList)
                ?: prefs[Keys.SAVED_SEARCHES].orEmpty().filter { it.isNotBlank() })
                .toMutableList()
            current.removeAll { it.equals(clean, ignoreCase = true) }
            prefs[Keys.SAVED_SEARCHES_JSON] = JSONArray(current).toString()
            prefs.remove(Keys.SAVED_SEARCHES)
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

    suspend fun saveEuConsentPrefs(
        analyticsEnabled: Boolean,
        personalizedRecommendationsEnabled: Boolean,
        marketingCookiesEnabled: Boolean = false,
        doNotSellOrShareOptOut: Boolean = false
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.EU_ANALYTICS_ENABLED] = analyticsEnabled
            prefs[Keys.EU_PERSONALIZED_RANKING] = personalizedRecommendationsEnabled
            prefs[Keys.EU_MARKETING_COOKIES] = marketingCookiesEnabled
            prefs[Keys.EU_DO_NOT_SELL_OPT_OUT] = doNotSellOrShareOptOut
        }
    }

    suspend fun saveComplianceCountryOverride(countryCode: String) {
        dataStore.edit { prefs ->
            if (countryCode.isBlank()) prefs.remove(Keys.COMPLIANCE_COUNTRY_OVERRIDE)
            else prefs[Keys.COMPLIANCE_COUNTRY_OVERRIDE] = countryCode.trim().uppercase()
        }
    }

    suspend fun acknowledgeEuPolicies(
        version: String = EuComplianceContent.POLICY_VERSION,
        jurisdiction: String = "",
        acknowledgedAtMillis: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.EU_POLICY_VERSION] = version
            prefs[Keys.EU_POLICY_JURISDICTION] = jurisdiction
            prefs[Keys.EU_POLICY_ACK_MILLIS] = acknowledgedAtMillis
        }
    }

    suspend fun toggleFollowSeller(sellerId: String): Boolean {
        val clean = sellerId.trim()
        if (clean.isEmpty()) return false
        var nowFollowing = false
        dataStore.edit { prefs ->
            val current = (prefs[Keys.FOLLOWED_SELLER_IDS_JSON]
                ?.let(::decodeStringList)
                ?: prefs[Keys.FOLLOWED_SELLER_IDS].orEmpty().filter { it.isNotBlank() })
                .toMutableList()
            nowFollowing = if (current.contains(clean)) {
                current.removeAll { it == clean }
                false
            } else {
                current.add(0, clean)
                true
            }
            prefs[Keys.FOLLOWED_SELLER_IDS_JSON] = JSONArray(current.take(100)).toString()
            prefs.remove(Keys.FOLLOWED_SELLER_IDS)
        }
        return nowFollowing
    }

    suspend fun setHasSeenOnboarding(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_ONBOARDING] = seen
        }
    }

    suspend fun saveThemeMode(modeName: String) {
        val clean = modeName.trim().uppercase().ifBlank { "SYSTEM" }
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = clean
        }
    }

    suspend fun saveReducedMotion(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.REDUCED_MOTION] = enabled
        }
    }

    suspend fun saveLastSeenNotificationsAt(timestampMillis: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_NOTIFICATIONS_MILLIS] = timestampMillis
        }
    }

    suspend fun saveDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR_ENABLED] = enabled
        }
    }

    suspend fun saveHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun saveDiscoverLayoutMode(modeName: String) {
        val clean = modeName.trim().uppercase().ifBlank { "LIST" }
        dataStore.edit { prefs ->
            prefs[Keys.DISCOVER_LAYOUT_MODE] = clean
        }
    }

    suspend fun saveCardDensity(densityName: String) {
        val clean = densityName.trim().uppercase().ifBlank { "COZY" }
        dataStore.edit { prefs ->
            prefs[Keys.CARD_DENSITY] = clean
        }
    }

    suspend fun saveDistanceUnit(unitName: String) {
        val clean = unitName.trim().uppercase().ifBlank { "AUTO" }
        dataStore.edit { prefs ->
            prefs[Keys.DISTANCE_UNIT] = clean
        }
    }

    suspend fun saveDefaultSortOption(sortName: String) {
        val clean = sortName.trim().uppercase().ifBlank { "FEATURED_FIRST" }
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_SORT_OPTION] = clean
        }
    }

    suspend fun saveDefaultRadiusKm(radiusKm: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_RADIUS_KM] = radiusKm.coerceIn(0L, 80L)
        }
    }

    suspend fun saveDataSaverEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DATA_SAVER_ENABLED] = enabled
        }
    }

    suspend fun saveNotificationPrefs(notifications: NotificationPrefs) {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIF_MESSAGES] = notifications.messagesEnabled
            prefs[Keys.NOTIF_OFFERS] = notifications.offersEnabled
            prefs[Keys.NOTIF_PRICE_DROPS] = notifications.priceDropsEnabled
            prefs[Keys.NOTIF_FOLLOWED_SELLERS] = notifications.followedSellersEnabled
            prefs[Keys.NOTIF_MEETUP_REMINDERS] = notifications.meetupRemindersEnabled
            prefs[Keys.NOTIF_LISTING_EXPIRY] = notifications.listingExpiryEnabled
            prefs[Keys.NOTIF_QUIET_ENABLED] = notifications.quietHoursEnabled
            prefs[Keys.NOTIF_QUIET_START] = notifications.quietStartHour.coerceIn(0, 23).toLong()
            prefs[Keys.NOTIF_QUIET_END] = notifications.quietEndHour.coerceIn(0, 23).toLong()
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
        val cappedPhotos = buildList {
            var inlineBytes = 0
            for (url in draft.photoUrls) {
                val clean = url.trim()
                if (clean.isEmpty()) continue
                if (clean.startsWith("data:image", ignoreCase = true)) {
                    if (inlineBytes + clean.length <= MAX_DRAFT_INLINE_PHOTO_CHARS) {
                        add(clean)
                        inlineBytes += clean.length
                    }
                } else {
                    add(clean)
                }
            }
        }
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
            put("photoUrls", JSONArray(cappedPhotos))
            put("safeZoneName", draft.safeZoneName)
            put("buyerProtectionEnabled", draft.buyerProtectionEnabled)
            put("locationName", draft.locationName)
            put("currentStep", draft.currentStep)
            put("updatedAtMillis", draft.updatedAtMillis)
        }.toString()
    }

    companion object {
        private const val MAX_DRAFT_INLINE_PHOTO_CHARS = 120_000

        @Volatile
        private var INSTANCE: UserPreferencesStore? = null

        fun getInstance(context: Context): UserPreferencesStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserPreferencesStore(context.applicationContext).also { INSTANCE = it }
            }
        }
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
