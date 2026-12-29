package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

/**
 * Observes the device's local calendar date and automatically refreshes:
 * - Right after local midnight (00:00) while the app stays open,
 * - Whenever the app returns to the foreground (ON_RESUME),
 * - Whenever the device date, time, or timezone changes.
 */
@Composable
fun rememberCurrentLocalDateMillis(): Long {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun refreshIfDateChanged() {
        val now = System.currentTimeMillis()
        if (DateUtils.currentLocalDateKey(now) != DateUtils.currentLocalDateKey(currentMillis)) {
            currentMillis = now
        }
    }

    // Automatic local-midnight ticker (wakes once per day right after 00:00)
    LaunchedEffect(currentMillis) {
        val waitMs = DateUtils.millisUntilNextLocalMidnight(System.currentTimeMillis()) + 500L
        delay(waitMs)
        currentMillis = System.currentTimeMillis()
    }

    // Refresh when returning to foreground on a new day
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshIfDateChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Refresh immediately when the OS date, clock, or timezone changes
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshIfDateChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return currentMillis
}
