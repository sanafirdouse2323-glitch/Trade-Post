package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.ui.theme.LocalHapticsEnabled

class AppHaptics(
    private val haptic: HapticFeedback,
    private val enabled: Boolean
) {
    fun tick() {
        if (enabled) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }

    fun confirm() {
        if (enabled) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
    }
}

@Composable
fun rememberAppHaptics(): AppHaptics {
    val haptic = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(haptic, enabled) { AppHaptics(haptic, enabled) }
}
