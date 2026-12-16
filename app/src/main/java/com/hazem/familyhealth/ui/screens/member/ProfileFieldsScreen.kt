package com.hazem.familyhealth.ui.screens.member

import com.hazem.familyhealth.ui.components.hideKeyboardOnTapOutside
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.ProfileField
import com.hazem.familyhealth.data.family.ProfileFieldType
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import kotlinx.coroutines.launch

@Composable
fun profileFieldTypeLabel(t: ProfileFieldType): String = stringResource(
    when (t) {
        ProfileFieldType.TEXT -> R.string.ftype_text
        ProfileFieldType.MULTILINE -> R.string.ftype_multiline
        ProfileFieldType.NUMBER -> R.string.ftype_number
        ProfileFieldType.DATE -> R.string.ftype_date
        ProfileFieldType.PHONE -> R.string.ftype_phone
    },
)

/** Add, rename, reorder or delete the extra fields shown in every member's profile. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileFieldsScreen(onBack: () -> Unit) {
    val repo = appContainer().familyRepository
    val fields by repo.profileFields.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ProfileField?>(null) }
    var deleting by remember { mutableStateOf<ProfileField?>(null) }

    fun move(f: ProfileField, delta: Int) {
        val list = fields.toMutableList()
        val from = list.indexOfFirst { it.id == f.id }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        scope.launch { repo.reorderProfileFields(list) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_fields_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.field_add_title)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(stringResource(R.string.profile_fields_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (fields.isEmpty()) {
                item { Text(stringResource(R.string.profile_fields_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp)) }
            }
            itemsIndexed(fields, key = { _, f -> f.id }) { index, f ->
                AppCard(Modifier.fillMaxWidth().animateItem()) {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(f.label, style = MaterialTheme.typography.titleSmall)
                            Text(profileFieldTypeLabel(f.type), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { move(f, -1) }, enabled = index > 0) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.action_move_up)) }
                        IconButton(onClick = { move(f, 1) }, enabled = index < fields.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_move_down)) }
                        IconButton(onClick = { renaming = f }) { Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit)) }
                        IconButton(onClick = { deleting = f }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }

    if (adding) {
        ProfileFieldDialog(null, onSave = { label, type -> scope.launch { repo.addProfileField(label, type) }; adding = false }, onDismiss = { adding = false })
    }
    renaming?.let { f ->
        ProfileFieldDialog(f, onSave = { label, _ -> scope.launch { repo.renameProfileField(f, label) }; renaming = null }, onDismiss = { renaming = null })
    }
    deleting?.let { f ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.field_delete_title),
            message = stringResource(R.string.field_delete_message, f.label),
            onConfirm = { scope.launch { repo.deleteProfileField(f) }; deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun ProfileFieldDialog(initial: ProfileField?, onSave: (String, ProfileFieldType) -> Unit, onDismiss: () -> Unit) {
    var label by rememberSaveable { mutableStateOf(initial?.label.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(initial?.type ?: ProfileFieldType.TEXT) }
    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.field_add_title else R.string.field_rename_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label, onValueChange = { label = it },
                    label = { Text(stringResource(R.string.field_label)) },
                    placeholder = { Text(stringResource(R.string.profile_field_hint)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = doneKeyboard(), keyboardActions = doneActions(),
                )
                if (initial == null) {
                    Text(stringResource(R.string.field_type), style = MaterialTheme.typography.titleSmall)
                    ProfileFieldType.entries.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().selectable(selected = t == type, role = Role.RadioButton, onClick = { type = t }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = t == type, onClick = null)
                            Text(profileFieldTypeLabel(t), modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(label, type) }, enabled = label.isNotBlank()) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}
