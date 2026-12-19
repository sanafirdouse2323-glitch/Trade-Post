package com.example.location

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

private const val TAG = "MapsLauncher"

object MapsLauncher {
    fun openLocationInGoogleMaps(
        context: Context,
        latitude: Double?,
        longitude: Double?,
        label: String,
        onError: (String) -> Unit = {}
    ) {
        try {
            val encodedLabel = Uri.encode(label.ifBlank { "Neighborhood" })
            val uri = if (latitude != null && longitude != null) {
                Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
            } else {
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedLabel")
            }
            val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                val webUri = if (latitude != null && longitude != null) {
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
                } else {
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedLabel")
                }
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, webUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to launch Google Maps", e)
            onError(e.localizedMessage ?: "No Maps or browser app available to open location.")
        }
    }

    fun openDirectionsInGoogleMaps(
        context: Context,
        latitude: Double?,
        longitude: Double?,
        destinationLabel: String,
        onError: (String) -> Unit = {}
    ) {
        try {
            val encoded = Uri.encode(destinationLabel.ifBlank { "Meetup Spot" })
            val navUri = if (latitude != null && longitude != null) {
                Uri.parse("google.navigation:q=$latitude,$longitude")
            } else {
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encoded")
            }
            val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (navIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(navIntent)
            } else {
                val webDirUri = if (latitude != null && longitude != null) {
                    Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
                } else {
                    Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encoded")
                }
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, webDirUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to launch directions", e)
            onError(e.localizedMessage ?: "No Maps or browser app available for directions.")
        }
    }

    fun openUrl(
        context: Context,
        url: String,
        onError: (String) -> Unit = {}
    ) {
        val trimmed = url.trim()
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        val host = parsed?.host
        if (parsed == null || (scheme != "https" && scheme != "http") || host.isNullOrBlank()) {
            Log.w(TAG, "Blocked invalid or unsupported URL scheme: $trimmed")
            onError("Invalid or unsupported web link.")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open URL: $trimmed", e)
            onError(e.localizedMessage ?: "Unable to open link.")
        }
    }
}
