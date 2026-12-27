package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// Intentional dynamic lookup paired with res/raw/keep.xml so builds succeed even when
// google-services.json does not define default_web_client_id.
private fun resolveDefaultWebClientId(context: Context): String? =
    runCatching {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else null
    }.getOrNull()
        ?.takeIf { it.isNotBlank() }

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    if (FirebaseApp.getApps(context).isEmpty()) {
        onAuthError("Firebase is not configured yet (missing google-services.json). You can keep using all marketplace features locally.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError("Google Sign-In configuration missing. You can keep using all marketplace features locally.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        val startMs = System.currentTimeMillis()
        try {
            val response = withTimeoutOrNull(30_000L) {
                credentialManager.getCredential(activity, request)
            }
            if (response == null) {
                onAuthError("Google Sign-In timed out. Check Google Play Services or network connection and try again.")
                return@launch
            }
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned")
            }
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = System.currentTimeMillis() - startMs
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed (${elapsedMs}ms): ${e.message}", e)
            if (elapsedMs < 350L) {
                onAuthError("Google Sign-In sheet could not open. You can keep using all marketplace features locally.")
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available on device: ${e.message}")
            onAuthError("No Google account found on this device. Add a Google account in device Settings or continue using LocalTrust locally.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. You can keep using all marketplace features locally.")
        }
    }
}

suspend fun reauthenticateWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    if (FirebaseApp.getApps(context).isEmpty()) {
        return Result.failure(IllegalStateException("Firebase is not configured"))
    }
    val currentUser = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("No signed-in user to re-authenticate"))
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("Unable to verify Google identity without an Activity"))
    val clientId = resolveDefaultWebClientId(context)
        ?: return Result.failure(IllegalStateException("Google Sign-In configuration missing"))
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    return try {
        val response = withTimeoutOrNull(30_000L) {
            credentialManager.getCredential(activity, request)
        } ?: return Result.failure(IllegalStateException("Google re-authentication timed out."))
        val cred = response.credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            currentUser.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unexpected credential type returned"))
        }
    } catch (e: GetCredentialCancellationException) {
        Result.failure(IllegalStateException("Google confirmation was cancelled. Account was not deleted.", e))
    } catch (e: NoCredentialException) {
        Result.failure(
            IllegalStateException(
                "No Google account found on this device. Add a Google account in device Settings and try again.",
                e
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Google re-authentication failed", e)
        Result.failure(e)
    }
}

suspend fun clearCredentialStateSafely(credentialManager: CredentialManager) {
    withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state: ${e.message}")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        clearCredentialStateSafely(credentialManager)
        runCatching { Firebase.auth.signOut() }
        onSignOutComplete()
    }
}
