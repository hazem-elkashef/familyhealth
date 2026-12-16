package com.hazem.familyhealth.ui.screens.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.data.records.RecordsRepository
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.records.displayLabel
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.fieldTypeLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryFieldsViewModel(private val repo: RecordsRepository, private val categoryId: Long) : ViewModel() {
    val category: StateFlow<Category?> = repo.category(categoryId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val fields: StateFlow<List<CategoryField>> = repo.fields(categoryId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(label: String, type: FieldType, contactKey: String?) = viewModelScope.launch { repo.addField(categoryId, label, type, contactKey) }
    fun rename(field: CategoryField, label: String, contactKey: String?) = viewModelScope.launch {
        repo.updateField(field.copy(label = label, contactNameKey = contactKey ?: field.contactNameKey))
    }
    fun remove(field: CategoryField) = viewModelScope.launch { repo.removeField(field) }
    fun restore(field: CategoryField) = viewModelScope.launch { repo.updateField(field.copy(isHidden = false)) }

    fun move(field: CategoryField, delta: Int) {
        val visible = fields.value.filter { !it.isHidden }.toMutableList()
        val from = visible.indexOfFirst { it.id == field.id }
        val to = from + delta
        if (from < 0 || to !in visible.indices) return
        visible.add(to, visible.removeAt(from))
        viewModelScope.launch { repo.reorderFields(visible + fields.value.filter { it.isHidden }) }
    }
}

/** Customise the form of a category: add, rename, reorder, hide or delete fields. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryFieldsScreen(categoryId: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "fields-$categoryId") { CategoryFieldsViewModel(it.recordsRepository, categoryId) }
    val category by vm.category.collectAsStateWithLifecycle()
    val fields by vm.fields.collectAsStateWithLifecycle()
    val visible = fields.filter { !it.isHidden }
    val hidden = fields.filter { it.isHidden }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<CategoryField?>(null) }
    var removing by remember { mutableStateOf<CategoryField?>(null) }
    val nameFields = visible.filter { it.type == FieldType.TEXT }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.category_fields))
                        Text(category?.displayName().orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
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
                Text(stringResource(R.string.fields_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Date is always first and can't be removed
            item {
                FieldRow(
                    title = stringResource(R.string.field_date),
                    subtitle = stringResource(R.string.field_date_locked),
                    leading = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp).size(18.dp))
                }
            }
            itemsIndexed(visible, key = { _, f -> f.id }) { index, field ->
                FieldRow(
                    title = field.displayLabel(),
                    subtitle = fieldTypeLabel(field.type),
                    modifier = Modifier.animateItem(),
                ) {
                    IconButton(onClick = { vm.move(field, -1) }, enabled = index > 0) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.action_move_up)) }
                    IconButton(onClick = { vm.move(field, 1) }, enabled = index < visible.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_move_down)) }
                    if (!field.isBuiltIn) {
                        IconButton(onClick = { renaming = field }) { Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit)) }
                    }
                    IconButton(onClick = { removing = field }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                }
            }
            if (hidden.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.fields_hidden), Modifier.padding(top = 8.dp)) }
                items(hidden, key = { it.id }) { field ->
                    FieldRow(title = field.displayLabel(), subtitle = fieldTypeLabel(field.type)) {
                        TextButton(onClick = { vm.restore(field) }) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.field_restore))
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        FieldEditorDialog(
            initial = null,
            nameFields = nameFields,
            onSave = { label, type, contact -> vm.add(label, type, contact); adding = false },
            onDismiss = { adding = false },
        )
    }
    renaming?.let { f ->
        FieldEditorDialog(
            initial = f,
            nameFields = nameFields.filter { it.id != f.id },
            onSave = { label, _, contact -> vm.rename(f, label, contact); renaming = null },
            onDismiss = { renaming = null },
        )
    }
    removing?.let { f ->
        val isPhone = f.type == FieldType.PHONE || f.type == FieldType.WHATSAPP
        val message = buildString {
            append(stringResource(if (f.isBuiltIn) R.string.field_hide_message else R.string.field_delete_message, f.displayLabel()))
            if (isPhone) append("\n\n").append(stringResource(R.string.field_phone_warning))
        }
        ConfirmDeleteDialog(
            title = stringResource(R.string.field_delete_title),
            message = message,
            onConfirm = { vm.remove(f); removing = null },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun FieldRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit,
) {
    AppCard(modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) { leading(); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            actions()
        }
    }
}
