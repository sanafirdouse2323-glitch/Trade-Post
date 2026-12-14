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
import com.example.ai.TradePostImageLoader
import com.example.ai.configureAppCheck
import com.example.data.local.LocalMarketplaceRepository
import com.example.ui.TradePostApp
import com.example.ui.theme.TradePostTheme
import com.google.firebase.Firebase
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
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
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
