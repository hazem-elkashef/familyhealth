package com.hazem.familyhealth.ui.backup

import com.hazem.familyhealth.ui.components.hideKeyboardOnTapOutside
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.backup.BackupState
import com.hazem.familyhealth.data.backup.WrongPasswordException
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Where the restore flow is. */
private sealed interface Restore {
    data object Idle : Restore
    data object Working : Restore
    data class Confirm(val uri: Uri, val name: String, val size: Long) : Restore
    data class Password(val file: File, val wrong: Boolean) : Restore
    data object Done : Restore
    data class Failed(val message: String?) : Restore
}

/**
 * What tapping the cloud icon does: back up right away, or — when no folder is set yet (or it was
 * lost) — open the folder picker once and back up into the chosen folder.
 */
@Composable
fun rememberBackupAction(onNeedsPassword: () -> Unit): () -> Unit {
    val app = appContainer()
    val manager = app.backupManager
    val settings = app.backupSettings
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { manager.setFolder(uri); manager.backupNow() }
    }
    return remember(manager) {
        {
            when (settings.status.value.state) {
                BackupState.NOT_CONNECTED, BackupState.NEEDS_FOLDER -> picker.launch(null)
                BackupState.NEEDS_PASSWORD -> onNeedsPassword()
                BackupState.RUNNING -> Unit
                else -> manager.backupNow()
            }
        }
    }
}

/** The status cloud: green ✓ backed up, orange ↑ changes not backed up yet, spinning while backing up. */
@Composable
fun BackupCloudIcon(state: BackupState, size: Dp = 24.dp) {
    val (icon, tint) = statusIcon(state)
    val angle = if (state == BackupState.RUNNING) {
        val t = rememberInfiniteTransition(label = "backup")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "spin").value
    } else 0f
    Icon(icon, contentDescription = statusTitle(state), tint = tint, modifier = Modifier.size(size).rotate(angle))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val app = appContainer()
    val manager = app.backupManager
    val settings = app.backupSettings
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val status by settings.status.collectAsStateWithLifecycle()

    var busy by remember { mutableStateOf(false) }
    var restore by remember { mutableStateOf<Restore>(Restore.Idle) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var confirmDisableEncryption by remember { mutableStateOf(false) }

    val errorText = stringResource(R.string.backup_error_generic)
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { manager.setFolder(uri); manager.backupNow() }
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, size) = runCatching { manager.fileInfo(uri) }.getOrDefault("backup" to 0L)
            restore = Restore.Confirm(uri, name, size)
        }
    }

    fun doRestore(file: File, password: CharArray?) {
        scope.launch {
            restore = Restore.Working
            restore = runCatching { manager.restore(file, password) }.fold(
                onSuccess = { Restore.Done },
                onFailure = { e -> if (e is WrongPasswordException) Restore.Password(file, wrong = true) else Restore.Failed(e.message) },
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_backup)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- Status / folder ----------
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val tint = statusIcon(status.state).second
                        Box(Modifier.size(48.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                            BackupCloudIcon(status.state, 26.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(statusTitle(status.state), style = MaterialTheme.typography.titleMedium)
                            status.folderName?.let {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (status.lastBackupAt > 0) {
                                Text(
                                    stringResource(R.string.backup_last, formatTime(status.lastBackupAt), formatSize(status.lastSize)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (status.state == BackupState.ERROR && !status.error.isNullOrBlank()) {
                        Text(status.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    when (status.state) {
                        BackupState.NOT_CONNECTED -> {
                            Text(stringResource(R.string.backup_intro), style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { pickFolder.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = null); Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_choose_folder))
                            }
                        }
                        BackupState.NEEDS_FOLDER -> Button(onClick = { pickFolder.launch(null) }) { Text(stringResource(R.string.backup_choose_folder)) }
                        BackupState.NEEDS_PASSWORD -> Button(onClick = { showPasswordDialog = true }) { Text(stringResource(R.string.backup_enter_password)) }
                        else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { manager.backupNow() }, enabled = status.state != BackupState.RUNNING) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_now))
                            }
                            TextButton(onClick = { pickFolder.launch(null) }) { Text(stringResource(R.string.backup_change_folder)) }
                        }
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_auto_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ---------- Encryption ----------
            SectionLabel(stringResource(R.string.backup_encryption))
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            if (settings.encrypted) confirmDisableEncryption = true else showPasswordDialog = true
                        }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.EnhancedEncryption, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.backup_encrypt), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.backup_encrypt_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = status.let { settings.encrypted }, onCheckedChange = { on ->
                            if (on) showPasswordDialog = true else confirmDisableEncryption = true
                        })
                    }
                    if (settings.encrypted) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().clickable { showPasswordDialog = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.backup_change_password), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            // ---------- Restore ----------
            SectionLabel(stringResource(R.string.backup_restore))
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.backup_restore_desc), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { pickFile.launch(arrayOf("*/*")) }, enabled = !busy && restore == Restore.Idle) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_restore_button))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // ---------- Dialogs ----------
    if (showPasswordDialog) {
        BackupPasswordDialog(
            onSave = { pw ->
                showPasswordDialog = false
                busy = true
                scope.launch {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { settings.setPassword(pw) }
                    pw.fill(' ')
                    busy = false
                    if (settings.state == BackupState.NEEDS_PASSWORD) settings.state = null
                    if (settings.folderUri != null) manager.backupNow()
                }
            },
            onDismiss = { showPasswordDialog = false },
        )
    }
    if (confirmDisableEncryption) {
        AlertDialog(
            onDismissRequest = { confirmDisableEncryption = false },
            title = { Text(stringResource(R.string.backup_disable_encryption_title)) },
            text = { Text(stringResource(R.string.backup_disable_encryption_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDisableEncryption = false; settings.disableEncryption(); manager.backupNow() }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { confirmDisableEncryption = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    when (val r = restore) {
        Restore.Idle -> Unit
        Restore.Working -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.backup_restoring)) },
            text = { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(24.dp)); Spacer(Modifier.width(12.dp)); Text(stringResource(R.string.backup_please_wait)) } },
            confirmButton = {},
        )
        is Restore.Confirm -> AlertDialog(
            onDismissRequest = { restore = Restore.Idle },
            title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
            text = { Text(stringResource(R.string.backup_restore_confirm_file, r.name, formatSize(r.size))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            restore = Restore.Working
                            runCatching { manager.copyIn(r.uri) }
                                .onSuccess { f -> if (manager.isEncrypted(f)) restore = Restore.Password(f, wrong = false) else doRestore(f, null) }
                                .onFailure { e -> restore = Restore.Failed(e.message) }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.backup_restore_it)) }
            },
            dismissButton = { TextButton(onClick = { restore = Restore.Idle }) { Text(stringResource(R.string.action_cancel)) } },
        )
        is Restore.Password -> EnterPasswordDialog(
            wrong = r.wrong,
            onOk = { pw -> doRestore(r.file, pw) },
            onDismiss = { r.file.delete(); restore = Restore.Idle },
        )
        Restore.Done -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.backup_restore_done_title)) },
            text = { Text(stringResource(R.string.backup_restore_done_body)) },
            confirmButton = { TextButton(onClick = { manager.restartApp() }) { Text(stringResource(R.string.backup_restart)) } },
        )
        is Restore.Failed -> AlertDialog(
            onDismissRequest = { restore = Restore.Idle },
            title = { Text(stringResource(R.string.backup_restore_failed)) },
            text = { Text(r.message ?: errorText) },
            confirmButton = { TextButton(onClick = { restore = Restore.Idle }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}

/** Set or change the backup password: twice, at least 8 characters, with a clear warning. */
@Composable
private fun BackupPasswordDialog(onSave: (CharArray) -> Unit, onDismiss: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var understood by remember { mutableStateOf(false) }
    val tooShort = pw.isNotEmpty() && pw.length < 8
    val mismatch = again.isNotEmpty() && again != pw
    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Key, contentDescription = null) },
        title = { Text(stringResource(R.string.backup_password_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.backup_password_explain), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pw, onValueChange = { pw = it },
                    label = { Text(stringResource(R.string.backup_password)) },
                    isError = tooShort,
                    supportingText = if (tooShort) { { Text(stringResource(R.string.backup_password_short)) } } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = doneKeyboard(KeyboardType.Password),
                    keyboardActions = doneActions(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = again, onValueChange = { again = it },
                    label = { Text(stringResource(R.string.backup_password_again)) },
                    isError = mismatch,
                    supportingText = if (mismatch) { { Text(stringResource(R.string.pin_mismatch)) } } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = doneKeyboard(KeyboardType.Password),
                    keyboardActions = doneActions(),
                    singleLine = true,
                )
                Row(
                    Modifier.fillMaxWidth().clickable { understood = !understood },
                    verticalAlignment = Alignment.Top,
                ) {
                    Checkbox(checked = understood, onCheckedChange = { understood = it })
                    Text(stringResource(R.string.backup_password_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(pw.toCharArray()) }, enabled = pw.length >= 8 && pw == again && understood) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun EnterPasswordDialog(wrong: Boolean, onOk: (CharArray) -> Unit, onDismiss: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Key, contentDescription = null) },
        title = { Text(stringResource(R.string.backup_enter_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.backup_encrypted_file), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pw, onValueChange = { pw = it },
                    label = { Text(stringResource(R.string.backup_password)) },
                    isError = wrong,
                    supportingText = if (wrong) { { Text(stringResource(R.string.backup_wrong_password)) } } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = doneKeyboard(KeyboardType.Password),
                    keyboardActions = doneActions(),
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onOk(pw.toCharArray()) }, enabled = pw.isNotEmpty()) { Text(stringResource(R.string.backup_restore_button)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun statusIcon(state: BackupState): Pair<ImageVector, Color> = when (state) {
    BackupState.UP_TO_DATE -> Icons.Outlined.CloudDone to FamilyHealthTheme.extended.success
    BackupState.PENDING -> Icons.Outlined.CloudUpload to FamilyHealthTheme.extended.warning
    BackupState.RUNNING -> Icons.Outlined.Sync to MaterialTheme.colorScheme.primary
    BackupState.NOT_CONNECTED -> Icons.Outlined.CloudOff to MaterialTheme.colorScheme.onSurfaceVariant
    BackupState.ERROR, BackupState.NEEDS_FOLDER, BackupState.NEEDS_PASSWORD -> Icons.Outlined.ErrorOutline to MaterialTheme.colorScheme.error
}

@Composable
fun statusTitle(state: BackupState): String = stringResource(
    when (state) {
        BackupState.NOT_CONNECTED -> R.string.backup_state_not_connected
        BackupState.PENDING -> R.string.backup_state_pending
        BackupState.RUNNING -> R.string.backup_state_running
        BackupState.UP_TO_DATE -> R.string.backup_state_ok
        BackupState.ERROR -> R.string.backup_state_error
        BackupState.NEEDS_FOLDER -> R.string.backup_state_folder
        BackupState.NEEDS_PASSWORD -> R.string.backup_state_password
    },
)

@Composable
private fun formatTime(millis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", locale))
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    else -> "${(bytes / 1024).coerceAtLeast(1)} KB"
}
