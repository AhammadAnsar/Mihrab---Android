package com.example.core.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Mihrab Sanctuary 3.0 restrained motion tokens.
 * Respects Android reduced-motion (ANIMATOR_DURATION_SCALE == 0).
 */
object MihrabMotion {
    const val PRESS_MS = 140
    const val QUICK_MS = 160
    const val NAV_MS = 210
    const val STANDARD_MS = 240
    const val NOTICE_MS = 340
    const val CALM_MS = 340

    fun isReducedMotion(context: Context): Boolean {
        return try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }

    @Composable
    fun rememberReducedMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) { isReducedMotion(context) }
    }

    fun <S> calmCrossfade(reducedMotion: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        val duration = if (reducedMotion) 0 else NAV_MS
        fadeIn(animationSpec = tween(duration, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(animationSpec = tween((duration * 0.75f).toInt(), easing = FastOutSlowInEasing))
    }
}
