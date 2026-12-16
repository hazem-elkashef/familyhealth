package com.hazem.familyhealth.ui.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hazem.familyhealth.R

/** Row of dots showing how many digits were typed. Shakes when [errorKey] changes. */
@Composable
fun PinDots(length: Int, filled: Int, color: Color, errorKey: Int) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(errorKey) {
        if (errorKey > 0) {
            for (x in listOf(18f, -16f, 12f, -8f, 4f, 0f)) shake.animateTo(x, spring(stiffness = 4000f))
        }
    }
    // Digits are always entered left to right, also in Arabic
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.graphicsLayer { translationX = shake.value },
        ) {
            repeat(length) { i ->
                val fill by animateColorAsState(if (i < filled) color else Color.Transparent, label = "dot")
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(fill)
                        .border(2.dp, color, CircleShape),
                )
            }
        }
    }
}

/**
 * Number pad. [onBiometric] shows a fingerprint key in the bottom-left corner when set.
 * Always laid out like a phone keypad (1 2 3 on top), whatever the app language.
 */
@Composable
fun PinPad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    contentColor: Color,
    keyColor: Color,
    onBiometric: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            listOf("123", "456", "789").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { d ->
                        Key(keyColor, enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDigit(d) }) {
                            Text(d.toString(), fontSize = 28.sp, color = contentColor)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                if (onBiometric != null) {
                    Key(Color.Transparent, true, onClick = onBiometric) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = stringResource(R.string.lock_use_biometric), tint = contentColor, modifier = Modifier.size(34.dp))
                    }
                } else {
                    Box(Modifier.size(KEY))
                }
                Key(keyColor, enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDigit('0') }) {
                    Text("0", fontSize = 28.sp, color = contentColor)
                }
                Key(Color.Transparent, enabled, onClick = onDelete) {
                    Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = stringResource(R.string.action_delete), tint = contentColor)
                }
            }
        }
    }
}

private val KEY = 74.dp

@Composable
private fun Key(color: Color, enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(KEY)
            .clip(CircleShape)
            .background(color)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
