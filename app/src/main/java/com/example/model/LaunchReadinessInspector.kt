package com.example.model

import android.content.Context
import android.content.pm.PackageManager
import com.example.BuildConfig
import com.google.firebase.FirebaseApp

/**
 * Single-source-of-truth runtime launch readiness snapshot used by Settings
 * and automated unit tests (zero duplicated placeholder lists).
 */
data class LaunchReadinessSnapshot(
    val firebaseConfigured: Boolean,
    val isDebugBuild: Boolean,
    val pendingOperatorTodos: Int,
    val supportedLanguageCodes: List<String>,
    val hasDeviceCamera: Boolean
) {
    val allCoreChecksReady: Boolean
        get() = firebaseConfigured && !isDebugBuild && pendingOperatorTodos == 0
}

object LaunchReadinessInspector {

    val SUPPORTED_LOCALES: List<Pair<String, String>> = listOf(
        "en" to "English",
        "de" to "Deutsch",
        "fr" to "Français",
        "es" to "Español",
        "hi" to "हिन्दी",
        "ar" to "العربية"
    )

    fun pendingOperatorTodoFields(): List<String> = listOf(
        EuComplianceContent.OPERATOR_LEGAL_NAME,
        EuComplianceContent.OPERATOR_ADDRESS,
        EuComplianceContent.OPERATOR_REGISTRATION,
        EuComplianceContent.OPERATOR_VAT_ID,
        EuComplianceContent.OPERATOR_SUPPORT_EMAIL,
        EuComplianceContent.OPERATOR_DPO_EMAIL,
        EuComplianceContent.OPERATOR_DSA_EMAIL,
        EuComplianceContent.OPERATOR_SUPERVISORY_AUTHORITY,
        EuComplianceContent.OPERATOR_DSC_AUTHORITY,
        EuComplianceContent.OPERATOR_DISPUTE_BODY,
        EuComplianceContent.LEMON_SQUEEZY_STORE_URL,
        RegionalComplianceRegistry.SAFETY_EMAIL,
        RegionalComplianceRegistry.DMCA_AGENT_EMAIL,
        RegionalComplianceRegistry.GRIEVANCE_OFFICER
    ).filter { it.contains("[TODO", ignoreCase = true) }

    fun inspect(context: Context): LaunchReadinessSnapshot {
        val firebaseReady = runCatching {
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
        val hasCamera = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        }.getOrDefault(false)
        return LaunchReadinessSnapshot(
            firebaseConfigured = firebaseReady,
            isDebugBuild = BuildConfig.DEBUG,
            pendingOperatorTodos = pendingOperatorTodoFields().size,
            supportedLanguageCodes = SUPPORTED_LOCALES.map { it.first },
            hasDeviceCamera = hasCamera
        )
    }
}
