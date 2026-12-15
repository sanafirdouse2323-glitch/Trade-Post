package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ai.TradePostImageLoader
import com.example.ai.configureAppCheck
import com.example.data.local.LocalMarketplaceRepository
import com.example.ui.TradePostApp
import com.example.ui.theme.TradePostTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        TradePostImageLoader.ensureInitialized(this)
        enableEdgeToEdge()
        setContent {
            TradePostTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val isFirebaseInitialized = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember(isFirebaseInitialized) {
        mutableStateOf(if (isFirebaseInitialized) Firebase.auth.currentUser else null)
    }

    DisposableEffect(isFirebaseInitialized) {
        if (!isFirebaseInitialized) {
            onDispose { }
        } else {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose {
                auth.removeAuthStateListener(listener)
            }
        }
    }

    val user = currentUser
    val isCloudSignedIn = user != null
    val uid = user?.uid ?: LocalMarketplaceRepository.LOCAL_GUEST_UID
    val displayName = user?.displayName
        ?: user?.email?.substringBefore("@")
        ?: "Local Neighbor"

    key(uid) {
        TradePostApp(
            currentUserId = uid,
            currentUserDisplayName = displayName,
            isCloudSignedIn = isCloudSignedIn
        )
    }
}
