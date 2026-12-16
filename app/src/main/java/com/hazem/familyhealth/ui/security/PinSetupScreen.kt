package com.hazem.familyhealth.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.security.UnlockResult
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.IconBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PinMode { SET, CHANGE, REMOVE }

private enum class Step { VERIFY_OLD, ENTER_NEW, CONFIRM_NEW }

/** Set a new PIN, change it (old PIN first) or turn it off (PIN required). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinSetupScreen(mode: PinMode, onDone: () -> Unit, onBack: () -> Unit) {
    val lock = appContainer().appLock
    var step by remember { mutableStateOf(if (mode == PinMode.SET) Step.ENTER_NEW else Step.VERIFY_OLD) }
    var pin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var newLength by remember { mutableIntStateOf(4) }
    var message by remember { mutableStateOf<String?>(null) }
    var errorKey by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    val expected = when (step) {
        Step.VERIFY_OLD -> lock.pinLength
        Step.ENTER_NEW -> newLength
        Step.CONFIRM_NEW -> firstPin.length
    }
    val wrongTemplate = stringResource(R.string.lock_wrong_pin)
    val lockedTemplate = stringResource(R.string.lock_locked_out)
    val mismatch = stringResource(R.string.pin_mismatch)

    LaunchedEffect(pin, step) {
        if (pin.length != expected || busy) return@LaunchedEffect
        when (step) {
            Step.VERIFY_OLD -> {
                busy = true
                val r = withContext(Dispatchers.Default) { lock.verify(pin) }
                busy = false
                when (r) {
                    UnlockResult.Success -> {
                        message = null
                        if (mode == PinMode.REMOVE) { lock.removePin(); onDone() } else step = Step.ENTER_NEW
                    }
                    is UnlockResult.Wrong -> { message = wrongTemplate.format(r.attemptsLeft); errorKey++ }
                    is UnlockResult.LockedOut -> { message = lockedTemplate.format(r.secondsLeft); errorKey++ }
                }
            }
            Step.ENTER_NEW -> { firstPin = pin; message = null; step = Step.CONFIRM_NEW }
            Step.CONFIRM_NEW -> {
                if (pin == firstPin) {
                    busy = true
                    withContext(Dispatchers.Default) { lock.setPin(pin) }
                    busy = false
                    onDone()
                } else {
                    message = mismatch
                    errorKey++
                    firstPin = ""
                    step = Step.ENTER_NEW
                }
            }
        }
        pin = ""
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(when (mode) { PinMode.SET -> R.string.pin_set_title; PinMode.CHANGE -> R.string.pin_change_title; PinMode.REMOVE -> R.string.pin_remove_title }))
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            IconBadge(Icons.Outlined.Lock, MaterialTheme.colorScheme.primary, size = 64.dp, iconSize = 34.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(
                    when (step) {
                        Step.VERIFY_OLD -> R.string.pin_enter_current
                        Step.ENTER_NEW -> R.string.pin_enter_new
                        Step.CONFIRM_NEW -> R.string.pin_confirm_new
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (step == Step.ENTER_NEW) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6).forEach { n ->
                        FilterChip(
                            selected = newLength == n,
                            onClick = { newLength = n; pin = "" },
                            label = { Text(stringResource(R.string.pin_digits, n)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            PinDots(length = expected, filled = pin.length, color = MaterialTheme.colorScheme.primary, errorKey = errorKey)
            Spacer(Modifier.height(12.dp))
            Text(message ?: " ", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            PinPad(
                onDigit = { d -> if (pin.length < expected && !busy) pin += d },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                contentColor = MaterialTheme.colorScheme.onSurface,
                keyColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                enabled = !busy,
            )
            if (mode == PinMode.SET && step == Step.ENTER_NEW) {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.pin_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
