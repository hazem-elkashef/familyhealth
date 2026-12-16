package com.hazem.familyhealth

import com.hazem.familyhealth.ui.components.hideKeyboardOnTapOutside
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.hazem.familyhealth.ui.FamilyHealthRoot
import com.hazem.familyhealth.ui.security.LockScreen
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : AppCompatActivity() {

    private val app get() = application as FamilyHealthApp

    /** Turning the screen off counts as leaving the app (for auto-lock). */
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) app.appLock.onScreenOff()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = app.settings
        val lock = app.appLock
        // Read once so the first frame already uses the saved font (no flicker).
        val initialFont = runBlocking { settings.font.first() }

        ContextCompat.registerReceiver(this, screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)

        // Screen privacy: block screenshots and hide the app's content in Recents
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                lock.screenSecure.collect { secure ->
                    if (secure) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            val dark = isSystemInDarkTheme()
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val font by settings.font.collectAsStateWithLifecycle(initialValue = initialFont)
            val locked by lock.locked.collectAsStateWithLifecycle()
            FamilyHealthTheme(darkTheme = dark, font = font) {
                // The lock sits on top, so the app keeps its place underneath
                // Keyboard rule: tapping outside a field hides the keyboard (every screen)
                Box(Modifier.fillMaxSize().hideKeyboardOnTapOutside()) {
                    FamilyHealthRoot(settings = settings)
                    if (locked) LockScreen(lock)
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        app.appLock.onUserLeaveHint()
    }

    override fun onStart() {
        super.onStart()
        app.appLock.onStart()
    }

    override fun onStop() {
        app.appLock.onStop(isChangingConfigurations)
        super.onStop()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
    }
}
