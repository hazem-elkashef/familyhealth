package com.hazem.familyhealth.ui.screens.categories

import com.hazem.familyhealth.ui.components.hideKeyboardOnTapOutside
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.ui.records.CategoryIcons
import com.hazem.familyhealth.ui.records.CategoryPalette
import com.hazem.familyhealth.ui.records.categoryColorPreview
import com.hazem.familyhealth.ui.records.displayLabel
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.fieldTypeLabel

/** Add or edit a custom category: name, icon and colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    initial: Category?,
    onSave: (name: String, iconKey: String, color: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by rememberSaveable { mutableStateOf(initial?.iconKey ?: "info") }
    var color by rememberSaveable { mutableLongStateOf(initial?.color ?: CategoryPalette[5]) }
    val preview = categoryColorPreview(color)

    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.category_add_title else R.string.category_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.category_name)) },
                    placeholder = { Text(stringResource(R.string.category_name_hint)) },
                    singleLine = true,
                    keyboardOptions = doneKeyboard(),
                    keyboardActions = doneActions(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.category_icon), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryIcons.all.forEach { (key, icon) ->
                        val selected = key == iconKey
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(if (selected) preview else preview.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) Color.White else preview, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                Text(stringResource(R.string.category_color), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryPalette.forEach { argb ->
                        val c = categoryColorPreview(argb)
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(c, CircleShape)
                                .then(if (argb == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = argb },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (argb == color) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), iconKey, color) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}

/** Delete a custom category: move its records to another category, or delete them for good. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteCategoryDialog(
    category: Category,
    recordCount: Int,
    others: List<Category>,
    onConfirm: (moveTo: Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    var move by remember { mutableStateOf(recordCount > 0) }
    var target by remember { mutableStateOf(others.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.category_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.category_delete_message, category.displayName()))
                if (recordCount > 0) {
                    ChoiceRow(selected = move, text = stringResource(R.string.category_delete_move)) { move = true }
                    if (move) {
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                            OutlinedTextField(
                                value = target?.displayName().orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                others.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.displayName()) }, onClick = { target = c; expanded = false })
                                }
                            }
                        }
                    }
                    ChoiceRow(selected = !move, text = stringResource(R.string.category_delete_records, recordCount)) { move = false }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(if (move && recordCount > 0) target?.id else null) },
                enabled = !(move && recordCount > 0 && target == null),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.action_delete)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}

@Composable
private fun ChoiceRow(selected: Boolean, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick, role = Role.RadioButton).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Add a field to a category's form, or rename a custom one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldEditorDialog(
    initial: CategoryField?,
    nameFields: List<CategoryField>,
    onSave: (label: String, type: FieldType, contactNameKey: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by rememberSaveable { mutableStateOf(initial?.label.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(initial?.type ?: FieldType.TEXT) }
    var contactKey by rememberSaveable { mutableStateOf(initial?.contactNameKey) }
    val types = listOf(FieldType.TEXT, FieldType.MULTILINE, FieldType.NUMBER, FieldType.PHONE, FieldType.WHATSAPP, FieldType.DATE, FieldType.ATTACHMENTS)
    val isPhone = type == FieldType.PHONE || type == FieldType.WHATSAPP

    AlertDialog(
        modifier = Modifier.hideKeyboardOnTapOutside(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.field_add_title else R.string.field_rename_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.field_label)) },
                    singleLine = true,
                    keyboardOptions = doneKeyboard(),
                    keyboardActions = doneActions(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (initial == null) {
                    Text(stringResource(R.string.field_type), style = MaterialTheme.typography.titleSmall)
                    types.forEach { t -> ChoiceRow(selected = t == type, text = fieldTypeLabel(t)) { type = t } }
                }
                if (isPhone && nameFields.isNotEmpty()) {
                    Text(stringResource(R.string.field_contact_name), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.field_contact_name_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChoiceRow(selected = contactKey == null, text = stringResource(R.string.field_contact_none)) { contactKey = null }
                    nameFields.forEach { f -> ChoiceRow(selected = contactKey == f.key, text = f.displayLabel()) { contactKey = f.key } }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(label.trim(), type, if (isPhone) contactKey else null) }, enabled = label.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}
