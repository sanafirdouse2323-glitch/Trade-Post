package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

sealed interface PhoneAuthUiState {
    data object Idle : PhoneAuthUiState
    data object SendingCode : PhoneAuthUiState
    data class CodeSent(
        val verificationId: String,
        val phoneNumber: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken? = null
    ) : PhoneAuthUiState
    data object Verifying : PhoneAuthUiState
    data class Verified(val phoneNumber: String, val linkedExistingAccount: Boolean) : PhoneAuthUiState
    data class Error(val message: String, val lastVerificationId: String? = null, val lastPhoneNumber: String? = null) : PhoneAuthUiState
}

internal fun Context?.findActivityForPhoneAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForPhoneAuth()
    else -> null
}

/**
 * Normalizes a dial code and local phone number into strict E.164 format (`+<digits>`, 7..15 digits).
 * Returns null if the combined number is malformed or outside E.164 bounds.
 */
internal fun normalizeE164PhoneNumber(
    countryDialCode: String,
    rawLocalNumber: String
): String? {
    val trimmedLocal = rawLocalNumber.trim()
    if (trimmedLocal.isEmpty()) return null
    if (trimmedLocal.any { !it.isDigit() && it != '+' && it != ' ' && it != '-' && it != '(' && it != ')' }) {
        return null
    }
    val candidate = if (trimmedLocal.startsWith("+")) {
        trimmedLocal
    } else {
        if (trimmedLocal.contains("+")) return null
        val trimmedDial = countryDialCode.trim()
        if (trimmedDial.any { !it.isDigit() && it != '+' }) return null
        val cleanDial = trimmedDial.filter { it.isDigit() }
        val cleanLocal = trimmedLocal.filter { it.isDigit() }.trimStart('0')
        if (cleanDial.isEmpty() || cleanLocal.isEmpty()) return null
        "+$cleanDial$cleanLocal"
    }
    if (candidate.indexOf('+', startIndex = 1) != -1) return null
    val digits = candidate.drop(1).filter { it.isDigit() }
    if (!candidate.startsWith("+") || digits.length !in 7..15) return null
    return "+$digits"
}

internal fun friendlyPhoneAuthError(throwable: Throwable): String {
    if (throwable is FirebaseTooManyRequestsException) {
        return "Too many SMS attempts right now. Please wait a bit before requesting another code, or continue with Google."
    }
    if (throwable is FirebaseAuthInvalidCredentialsException) {
        return "Invalid phone number or verification code. Please check your digits and try again."
    }
    val authCode = (throwable as? FirebaseAuthException)?.errorCode.orEmpty()
    val msg = throwable.message.orEmpty()
    return when {
        authCode.equals("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            msg.contains("operation-not-allowed", ignoreCase = true) ||
            msg.contains("not enabled", ignoreCase = true) ->
            "SMS sign-in isn't enabled on this Firebase project yet. Enable Authentication → Sign-in method → Phone (and add SHA-1/SHA-256) in the Firebase Console, or sign in with Google."
        authCode.equals("ERROR_INVALID_APP_CREDENTIAL", ignoreCase = true) ||
            authCode.equals("ERROR_APP_NOT_AUTHORIZED", ignoreCase = true) ||
            msg.contains("app credential", ignoreCase = true) ->
            "App verification for SMS isn't configured yet (SHA-1/SHA-256 or Play Integrity required in Firebase Console). Please sign in with Google for now."
        authCode.equals("ERROR_CREDENTIAL_ALREADY_IN_USE", ignoreCase = true) ->
            "This phone number is already linked to another LocalTrust account."
        authCode.equals("ERROR_SESSION_EXPIRED", ignoreCase = true) ->
            "That SMS code expired. Please request a new code."
        authCode.equals("ERROR_QUOTA_EXCEEDED", ignoreCase = true) ->
            "SMS quota exceeded for this project. Please try again later or sign in with Google."
        else -> throwable.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to complete SMS verification. Please try again or continue with Google."
    }
}

fun sendPhoneVerificationCode(
    context: Context,
    phoneNumberE164: String,
    scope: CoroutineScope,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    linkToCurrentUser: Boolean = false,
    onStateChange: (PhoneAuthUiState) -> Unit
) {
    val activity = context.findActivityForPhoneAuth() ?: run {
        onStateChange(PhoneAuthUiState.Error("Unable to start SMS verification without an Activity context."))
        return
    }
    if (FirebaseApp.getApps(context).isEmpty()) {
        onStateChange(PhoneAuthUiState.Error("Firebase is not configured yet. Continue using LocalTrust locally or configure Firebase first."))
        return
    }

    onStateChange(PhoneAuthUiState.SendingCode)
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                completePhoneCredential(
                    credential = credential,
                    phoneNumber = phoneNumberE164,
                    linkToCurrentUser = linkToCurrentUser,
                    onStateChange = onStateChange
                )
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.w("PhoneAuth", "Phone verification failed: ${e.message}", e)
            onStateChange(PhoneAuthUiState.Error(friendlyPhoneAuthError(e)))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onStateChange(
                PhoneAuthUiState.CodeSent(
                    verificationId = verificationId,
                    phoneNumber = phoneNumberE164,
                    resendToken = token
                )
            )
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.w("PhoneAuth", "Unable to start verifyPhoneNumber", e)
        onStateChange(PhoneAuthUiState.Error(friendlyPhoneAuthError(e)))
    }
}

fun verifyPhoneSmsCode(
    verificationId: String,
    smsCode: String,
    phoneNumberE164: String,
    scope: CoroutineScope,
    linkToCurrentUser: Boolean = false,
    onStateChange: (PhoneAuthUiState) -> Unit
) {
    val cleanCode = smsCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onStateChange(
            PhoneAuthUiState.Error(
                message = "Enter the 6-digit SMS code sent to $phoneNumberE164.",
                lastVerificationId = verificationId,
                lastPhoneNumber = phoneNumberE164
            )
        )
        return
    }
    scope.launch {
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        completePhoneCredential(
            credential = credential,
            phoneNumber = phoneNumberE164,
            linkToCurrentUser = linkToCurrentUser,
            onStateChange = onStateChange,
            fallbackVerificationId = verificationId
        )
    }
}

private suspend fun completePhoneCredential(
    credential: PhoneAuthCredential,
    phoneNumber: String,
    linkToCurrentUser: Boolean,
    onStateChange: (PhoneAuthUiState) -> Unit,
    fallbackVerificationId: String? = null
) {
    onStateChange(PhoneAuthUiState.Verifying)
    try {
        val existingUser = Firebase.auth.currentUser
        val linked = linkToCurrentUser && existingUser != null
        if (linked) {
            existingUser.linkWithCredential(credential).await()
        } else {
            Firebase.auth.signInWithCredential(credential).await()
        }
        onStateChange(PhoneAuthUiState.Verified(phoneNumber = phoneNumber, linkedExistingAccount = linked))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("PhoneAuth", "Phone credential sign-in failed", e)
        onStateChange(
            PhoneAuthUiState.Error(
                message = friendlyPhoneAuthError(e),
                lastVerificationId = fallbackVerificationId,
                lastPhoneNumber = phoneNumber
            )
        )
    }
}
