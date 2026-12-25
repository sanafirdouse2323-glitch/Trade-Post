package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val RELEASE_TAG = "AppCheckInit"

internal fun installAppCheckProvider(context: Context, intent: Intent?) {
    val siteKey = runCatching { context.getString(R.string.recaptcha_site_key) }
        .getOrNull()
        .orEmpty()
    if (siteKey.isNotBlank()) {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        Log.d(RELEASE_TAG, "RecaptchaAppCheckProviderFactory installed.")
    } else {
        Log.e(RELEASE_TAG, "recaptcha_site_key string resource is missing or blank.")
    }
}
