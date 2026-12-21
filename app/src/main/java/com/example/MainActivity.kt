package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.TradePostImageLoader
import com.example.ai.configureAppCheck
import com.example.data.local.LocalMarketplaceRepository
import com.example.data.local.PersistedUserPrefs
import com.example.data.local.UserPreferencesStore
import com.example.model.CardDensity
import com.example.ui.TradePostApp
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TradePostTheme
import com.example.util.ListingDeepLinkParser
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkListingKey = MutableStateFlow<String?>(null)
    private val pendingDeepLinkBusinessSlug = MutableStateFlow<String?>(null)
    private val pendingShortcutAction = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        handleDeepLinkIntent(intent)
        TradePostImageLoader.ensureInitialized(this)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsStore = remember(context) { UserPreferencesStore(context) }
            val prefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = PersistedUserPrefs())
            val themeMode = ThemeMode.fromStored(prefs.themeModeName)
            val useDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val deepLinkKey by pendingDeepLinkListingKey.collectAsStateWithLifecycle()
            val deepLinkBusinessSlug by pendingDeepLinkBusinessSlug.collectAsStateWithLifecycle()
            val shortcutAction by pendingShortcutAction.collectAsStateWithLifecycle()
            val cardDensity = CardDensity.fromStored(prefs.cardDensityName)
            TradePostTheme(
                darkTheme = useDark,
                reducedMotion = prefs.reducedMotion,
                dynamicColor = prefs.dynamicColorEnabled,
                hapticsEnabled = prefs.hapticsEnabled,
                cardDensity = cardDensity
            ) {
                AppContent(
                    pendingDeepLinkListingKey = deepLinkKey,
                    onConsumeDeepLink = { pendingDeepLinkListingKey.value = null },
                    pendingDeepLinkBusinessSlug = deepLinkBusinessSlug,
                    onConsumeBusinessDeepLink = { pendingDeepLinkBusinessSlug.value = null },
                    pendingShortcutAction = shortcutAction,
                    onConsumeShortcutAction = { pendingShortcutAction.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data
        if (uri?.scheme.equals("localtrust", ignoreCase = true) &&
            uri?.host.equals("shortcut", ignoreCase = true)
        ) {
            val action = uri?.pathSegments?.firstOrNull()?.lowercase()?.takeIf { it.isNotBlank() }
            if (action != null) {
                pendingShortcutAction.value = action
            }
            return
        }
        val key = ListingDeepLinkParser.parseListingKey(intent.dataString)
        if (!key.isNullOrBlank()) {
            pendingDeepLinkListingKey.value = key
            return
        }
        val businessSlug = ListingDeepLinkParser.parseBusinessSlug(intent.dataString)
        if (!businessSlug.isNullOrBlank()) {
            pendingDeepLinkBusinessSlug.value = businessSlug
        }
    }
}

@Composable
fun AppContent(
    pendingDeepLinkListingKey: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    pendingDeepLinkBusinessSlug: String? = null,
    onConsumeBusinessDeepLink: () -> Unit = {},
    pendingShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {}
) {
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
            isCloudSignedIn = isCloudSignedIn,
            pendingDeepLinkListingKey = pendingDeepLinkListingKey,
            onConsumeDeepLink = onConsumeDeepLink,
            pendingDeepLinkBusinessSlug = pendingDeepLinkBusinessSlug,
            onConsumeBusinessDeepLink = onConsumeBusinessDeepLink,
            pendingShortcutAction = pendingShortcutAction,
            onConsumeShortcutAction = onConsumeShortcutAction
        )
    }
}
