package com.hazem.familyhealth.ui.security

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.security.AppLock
import com.hazem.familyhealth.data.security.UnlockResult
import com.hazem.familyhealth.ui.components.AppLogo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Full-screen lock shown above the app (the app underneath keeps its state). */
@Composable
fun LockScreen(lock: AppLock) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var errorKey by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var lockoutLeft by remember { mutableIntStateOf(lock.lockoutSecondsLeft()) }
    var showForgot by remember { mutableStateOf(false) }
    val length = lock.pinLength

    val bioTitle = stringResource(R.string.lock_biometric_title)
    val bioSubtitle = stringResource(R.string.lock_biometric_subtitle)
    val bioNegative = stringResource(R.string.lock_use_pin)
    val askBiometric: (() -> Unit)? = if (lock.biometricEnabled && lock.biometricAvailable()) {
        { showBiometricPrompt(context, bioTitle, bioSubtitle, bioNegative, onSuccess = { lock.unlock() }) }
    } else null

    // Offer fingerprint / face straight away
    LaunchedEffect(Unit) { askBiometric?.invoke() }

    // Count down a temporary lockout after too many wrong PINs
    LaunchedEffect(lockoutLeft) {
        if (lockoutLeft > 0) { delay(1000); lockoutLeft = lock.lockoutSecondsLeft() }
    }

    val wrongTemplate = stringResource(R.string.lock_wrong_pin)
    LaunchedEffect(pin) {
        if (pin.length == length && !checking) {
            checking = true
            // Hashing takes a moment: keep it off the main thread
            val result = withContext(Dispatchers.Default) { lock.unlockWithPin(pin) }
            when (result) {
                UnlockResult.Success -> message = null
                is UnlockResult.Wrong -> { message = wrongTemplate.format(result.attemptsLeft); errorKey++ }
                is UnlockResult.LockedOut -> { message = null; lockoutLeft = result.secondsLeft; errorKey++ }
            }
            pin = ""
            checking = false
        }
    }

    // Back leaves the app instead of revealing it
    BackHandler { (context as? Activity)?.moveTaskToBack(true) }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF0B3B4A)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0E7490), Color(0xFF0B3B4A))))
                .safeDrawingPadding(),
        ) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppLogo(size = 64.dp)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(stringResource(R.string.lock_enter_pin), style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(28.dp))
                PinDots(length = length, filled = pin.length, color = Color.White, errorKey = errorKey)
                Spacer(Modifier.height(14.dp))
                Text(
                    when {
                        lockoutLeft > 0 -> stringResource(R.string.lock_locked_out, lockoutLeft)
                        message != null -> message.orEmpty()
                        else -> " "
                    },
                    color = Color(0xFFFFD6D6),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                PinPad(
                    onDigit = { d -> if (pin.length < length && lockoutLeft == 0 && !checking) pin += d },
                    onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                    contentColor = Color.White,
                    keyColor = Color.White.copy(alpha = 0.12f),
                    onBiometric = askBiometric,
                    enabled = lockoutLeft == 0 && !checking,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { showForgot = true }) {
                    Text(stringResource(R.string.lock_forgot), color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }

    if (showForgot) {
        AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text(stringResource(R.string.lock_forgot)) },
            text = { Text(stringResource(R.string.lock_forgot_body)) },
            confirmButton = { TextButton(onClick = { showForgot = false }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}
