package com.hazem.familyhealth.ui.security

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.security.AutoLock
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard

/** Settings › Security: PIN, fingerprint / face, auto-lock and screen privacy. */
@Composable
fun SecuritySettingsCard(onPinFlow: (PinMode) -> Unit) {
    val lock = appContainer().appLock
    val context = LocalContext.current
    // Re-read the settings whenever they change
    val version by lock.version.collectAsStateWithLifecycle()
    val pinSet = remember(version) { lock.isPinSet }
    val bioOn = remember(version) { lock.biometricEnabled }
    val auto = remember(version) { lock.autoLock }
    val secure = remember(version) { lock.screenSecureEnabled }
    val bioAvailable = remember { lock.biometricAvailable() }

    val bioTitle = stringResource(R.string.lock_biometric_title)
    val bioSubtitle = stringResource(R.string.bio_enable_subtitle)
    val cancel = stringResource(R.string.action_cancel)

    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 6.dp)) {
            SwitchRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.sec_pin_lock),
                subtitle = stringResource(if (pinSet) R.string.sec_pin_on else R.string.sec_pin_off),
                checked = pinSet,
                onChange = { on -> onPinFlow(if (on) PinMode.SET else PinMode.REMOVE) },
            )
            if (pinSet) {
                Divider()
                ClickRow(Icons.Outlined.Password, stringResource(R.string.pin_change_title)) { onPinFlow(PinMode.CHANGE) }
                Divider()
                SwitchRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = stringResource(R.string.sec_biometric),
                    subtitle = stringResource(if (bioAvailable) R.string.sec_biometric_desc else R.string.sec_biometric_unavailable),
                    checked = bioOn,
                    enabled = bioAvailable,
                    onChange = { on ->
                        // Confirm with a real scan before turning it on
                        if (on) showBiometricPrompt(context, bioTitle, bioSubtitle, cancel, onSuccess = { lock.biometricEnabled = true })
                        else lock.biometricEnabled = false
                    },
                )
                Divider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.sec_auto_lock), style = MaterialTheme.typography.titleSmall)
                    }
                    val options = listOf(
                        AutoLock.IMMEDIATELY to R.string.auto_lock_now,
                        AutoLock.ONE_MINUTE to R.string.auto_lock_1m,
                        AutoLock.FIVE_MINUTES to R.string.auto_lock_5m,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        options.forEachIndexed { i, (value, label) ->
                            SegmentedButton(
                                selected = auto == value,
                                onClick = { lock.autoLock = value },
                                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }
            Divider()
            SwitchRow(
                icon = Icons.Outlined.ScreenLockPortrait,
                title = stringResource(R.string.sec_screen_privacy),
                subtitle = stringResource(R.string.sec_screen_privacy_desc),
                checked = secure,
                onChange = { lock.screenSecureEnabled = it },
            )
        }
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ClickRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}
