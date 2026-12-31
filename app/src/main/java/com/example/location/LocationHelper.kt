package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.model.LocationPrivacyHelper
import com.example.model.MarketplaceRegions
import com.example.model.OriginConfidence
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedCountryResult(
    val countryCode: String,
    val confidence: OriginConfidence
)

data class GpsLocationResult(
    val latitude: Double,
    val longitude: Double,
    val neighborhoodLabel: String,
    val countryCode: String? = null,
    val stateName: String? = null,
    val cityName: String? = null,
    val localityName: String? = null
)

object LocationHelper {

    private const val FRESH_LOCATION_MAX_AGE_MS = 2 * 60 * 1000L
    private const val PROVIDER_TIMEOUT_MS = 2_500L

    val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    fun formatApproximateCoordsHint(latitude: Double, longitude: Double): String {
        val approxLat = LocationPrivacyHelper.roundCoordinate(latitude) ?: latitude
        val approxLon = LocationPrivacyHelper.roundCoordinate(longitude) ?: longitude
        return "Area locked (~1.1 km: ${String.format(Locale.US, "%.2f", approxLat)}, ${String.format(Locale.US, "%.2f", approxLon)})"
    }

    fun computeDistanceLabel(
        fromLat: Double?,
        fromLon: Double?,
        toLat: Double?,
        toLon: Double?,
        countryCode: String? = null,
        unitOverride: com.example.model.DistanceUnit = com.example.model.DistanceUnit.AUTO
    ): String? {
        if (fromLat == null || fromLon == null || toLat == null || toLon == null) return null
        val km = com.example.model.haversineDistanceKm(fromLat, fromLon, toLat, toLon)
        val usesKm = unitOverride.usesKilometers(countryCode)
        return com.example.model.formatDistance(km, usesKm)
    }

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<GpsLocationResult> = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) {
            return@withContext Result.failure(IllegalStateException("Location permission not granted"))
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext Result.failure(IllegalStateException("Location service unavailable"))

        val bestLastKnown = findBestLastKnownLocation(locationManager)
        val now = System.currentTimeMillis()
        var location: Location? = bestLastKnown?.takeIf {
            (now - it.time) in 0L..FRESH_LOCATION_MAX_AGE_MS
        }

        if (location == null) {
            val providers = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
                ) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    add(LocationManager.GPS_PROVIDER)
                }
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    add(LocationManager.NETWORK_PROVIDER)
                }
            }

            location = withTimeoutOrNull(4_500L) {
                for (provider in providers) {
                    val candidate = getCurrentFromProvider(context, locationManager, provider)
                    if (candidate != null) return@withTimeoutOrNull candidate
                }
                null
            }
        }

        val resolvedLocation = location ?: bestLastKnown
            ?: return@withContext Result.failure(
                IllegalStateException("GPS signal unavailable. Enable device Location or enter locality manually.")
            )

        val geocoded = reverseGeocodeDetails(context, resolvedLocation.latitude, resolvedLocation.longitude)
        Result.success(geocoded)
    }

    /**
     * Resolves the device's probable physical country without requesting extra permissions.
     * Priority: granted foreground last-known/cached GPS -> SIM/cellular network ISO -> device locale.
     */
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCountry(context: Context): DetectedCountryResult? = withContext(Dispatchers.IO) {
        // 1. Granted foreground GPS (last-known first so app launch stays instant)
        if (hasLocationPermission(context)) {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val lastKnown = locationManager?.let(::findBestLastKnownLocation)
            val resolvedLoc = lastKnown ?: withTimeoutOrNull(2_000L) {
                locationManager?.let { lm ->
                    val provider = when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
                        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                        else -> null
                    }
                    if (provider != null) getCurrentFromProvider(context, lm, provider) else null
                }
            }
            if (resolvedLoc != null) {
                val gpsCode = reverseGeocodeDetails(context, resolvedLoc.latitude, resolvedLoc.longitude)
                    .countryCode
                    ?.let(::normalizeSupportedCountryCode)
                if (gpsCode != null) {
                    return@withContext DetectedCountryResult(gpsCode, OriginConfidence.GPS)
                }
            }
        }

        // 2. Cellular network / SIM country ISO (requires zero runtime permissions)
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        if (telephony != null) {
            val networkIso = runCatching { telephony.networkCountryIso }.getOrNull()
                ?.let(::normalizeSupportedCountryCode)
            if (networkIso != null) {
                return@withContext DetectedCountryResult(networkIso, OriginConfidence.SIM_NETWORK)
            }
            val simIso = runCatching { telephony.simCountryIso }.getOrNull()
                ?.let(::normalizeSupportedCountryCode)
            if (simIso != null) {
                return@withContext DetectedCountryResult(simIso, OriginConfidence.SIM_NETWORK)
            }
        }

        // 3. Device locale fallback
        val localeCode = normalizeSupportedCountryCode(Locale.getDefault().country)
            ?: normalizeSupportedCountryCode(MarketplaceRegions.defaultCountryCode())
        localeCode?.let { DetectedCountryResult(it, OriginConfidence.LOCALE) }
    }

    private fun normalizeSupportedCountryCode(raw: String?): String? {
        val code = raw?.trim()?.uppercase(Locale.US) ?: return null
        if (code.length != 2 || !code.all { it in 'A'..'Z' }) return null
        return if (MarketplaceRegions.findCountry(code) != null) code else null
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(locationManager: LocationManager): Location? {
        val allProviders = runCatching { locationManager.getProviders(true) }.getOrDefault(emptyList())
        var best: Location? = null
        for (provider in allProviders) {
            val candidate = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (candidate != null && (best == null || candidate.time > best.time)) {
                best = candidate
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentFromProvider(
        context: Context,
        locationManager: LocationManager,
        provider: String
    ): Location? = withTimeoutOrNull(PROVIDER_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    locationManager,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { loc ->
                    if (cont.isActive) {
                        cont.resume(loc)
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private suspend fun reverseGeocodeDetails(
        context: Context,
        latitude: Double,
        longitude: Double
    ): GpsLocationResult {
        if (!Geocoder.isPresent()) {
            return GpsLocationResult(latitude, longitude, "")
        }
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(2_500L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocation(latitude, longitude, 1) { list ->
                                if (cont.isActive) cont.resume(list)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                }.orEmpty()
            } else {
                withTimeoutOrNull(2_500L) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)
                }.orEmpty()
            }

            val first = addresses.firstOrNull() ?: return GpsLocationResult(latitude, longitude, "")
            val subLoc = first.subLocality?.takeIf { it.isNotBlank() }
            val city = first.locality?.takeIf { it.isNotBlank() }
            val state = first.adminArea?.takeIf { it.isNotBlank() }
            val countryCode = first.countryCode?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
            val parts = listOfNotNull(
                subLoc,
                city,
                state?.takeIf { subLoc.isNullOrBlank() }
            ).distinct()
            val label = parts.joinToString(", ").take(60)
            GpsLocationResult(
                latitude = latitude,
                longitude = longitude,
                neighborhoodLabel = label,
                countryCode = countryCode,
                stateName = state,
                cityName = city,
                localityName = subLoc ?: city
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GpsLocationResult(latitude, longitude, "")
        }
    }
}
