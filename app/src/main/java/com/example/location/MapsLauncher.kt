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

    fun openUrl(
        context: Context,
        url: String,
        onError: (String) -> Unit = {}
    ) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open URL: $url", e)
            onError(e.localizedMessage ?: "Unable to open link.")
        }
    }
}
