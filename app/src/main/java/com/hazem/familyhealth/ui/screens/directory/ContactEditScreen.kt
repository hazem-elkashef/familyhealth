package com.hazem.familyhealth.ui.screens.directory

import androidx.compose.ui.text.input.KeyboardCapitalization
import com.hazem.familyhealth.ui.components.multiLineKeyboard
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.directory.ContactType
import com.hazem.familyhealth.data.directory.DirectoryContact
import com.hazem.familyhealth.data.directory.DirectoryRepository
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.SectionLabel
import kotlinx.coroutines.launch

/** Starting values when completing a contact that was collected from records. */
data class ContactPrefill(
    val name: String = "",
    val type: ContactType = ContactType.DOCTOR,
    val specialty: String = "",
    val phones: List<String> = emptyList(),
    val whatsapps: List<String> = emptyList(),
)

class ContactEditViewModel(
    private val repo: DirectoryRepository,
    private val contactId: Long,
    prefill: ContactPrefill,
) : ViewModel() {
    val isEditing = contactId != 0L
    var loading by mutableStateOf(isEditing)
        private set
    var saving by mutableStateOf(false)
        private set
    var showErrors by mutableStateOf(false)
        private set

    var name by mutableStateOf(prefill.name)
    var type by mutableStateOf(prefill.type)
    var specialty by mutableStateOf(prefill.specialty)
    var notes by mutableStateOf("")
    val phones = mutableStateListOf<String>().apply { addAll(prefill.phones.ifEmpty { listOf("") }) }
    val whatsapps = mutableStateListOf<String>().apply { addAll(prefill.whatsapps) }
    private var original: DirectoryContact? = null

    val nameError get() = showErrors && name.isBlank()
    val numbersError get() = showErrors && (phones + whatsapps).none { it.any(Char::isDigit) }

    init {
        if (isEditing) viewModelScope.launch {
            repo.get(contactId)?.let { c ->
                original = c
                name = c.name
                type = ContactType.fromKey(c.type)
                specialty = c.specialty.orEmpty()
                notes = c.notes.orEmpty()
                phones.clear(); phones.addAll(c.phones.ifEmpty { listOf("") })
                whatsapps.clear(); whatsapps.addAll(c.whatsapps)
            }
            loading = false
        }
    }

    fun save(onDone: () -> Unit) {
        showErrors = true
        if (name.isBlank() || numbersError || saving) return
        saving = true
        viewModelScope.launch {
            val base = original ?: DirectoryContact(name = "", type = type.key)
            repo.save(
                base.copy(
                    name = name.trim(),
                    type = type.key,
                    specialty = specialty.trim().ifEmpty { null },
                    phones = phones.map { it.trim() }.filter { it.any(Char::isDigit) }.distinct(),
                    whatsapps = whatsapps.map { it.trim() }.filter { it.any(Char::isDigit) }.distinct(),
                    notes = notes.trim().ifEmpty { null },
                ),
            )
            saving = false
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val c = original ?: return
        viewModelScope.launch { repo.delete(c); onDone() }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactEditScreen(
    contactId: Long,
    prefill: ContactPrefill,
    onBack: () -> Unit,
) {
    val vm = appViewModel(key = "contact-$contactId-${prefill.hashCode()}") {
        ContactEditViewModel(it.directoryRepository, contactId, prefill)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (vm.isEditing) R.string.contact_edit_title else R.string.contact_add_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    if (vm.isEditing) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = { vm.save(onBack) },
                    enabled = !vm.loading && !vm.saving,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text(stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium) }
            }
        },
    ) { padding ->
        if (vm.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = vm.name,
                onValueChange = { vm.name = it },
                label = { Text(stringResource(R.string.contact_name)) },
                isError = vm.nameError,
                supportingText = if (vm.nameError) { { Text(stringResource(R.string.member_name_required)) } } else null,
                singleLine = true,
                keyboardOptions = doneKeyboard(capitalization = KeyboardCapitalization.Words),
                keyboardActions = doneActions(),
                modifier = Modifier.fillMaxWidth(),
            )
            SectionLabel(stringResource(R.string.contact_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContactType.entries.forEach { t ->
                    FilterChip(
                        selected = vm.type == t,
                        onClick = { vm.type = t },
                        label = { Text(t.label()) },
                        leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            OutlinedTextField(
                value = vm.specialty,
                onValueChange = { vm.specialty = it },
                label = { Text(stringResource(R.string.field_specialty)) },
                singleLine = true,
                keyboardOptions = doneKeyboard(),
                keyboardActions = doneActions(),
                modifier = Modifier.fillMaxWidth(),
            )
            NumberList(stringResource(R.string.contact_phones), vm.phones, Icons.Outlined.Call)
            NumberList(stringResource(R.string.contact_whatsapps), vm.whatsapps, Icons.AutoMirrored.Outlined.Chat)
            if (vm.numbersError) {
                Text(stringResource(R.string.contact_number_required), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                value = vm.notes,
                onValueChange = { vm.notes = it },
                label = { Text(stringResource(R.string.field_notes)) },
                minLines = 2,
                keyboardOptions = multiLineKeyboard(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.contact_delete_title),
            message = stringResource(R.string.contact_delete_message, vm.name),
            onConfirm = { confirmDelete = false; vm.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Editable list of numbers with + to add another and × to remove one. */
@Composable
private fun NumberList(title: String, numbers: SnapshotStateList<String>, icon: ImageVector) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(title)
        numbers.forEachIndexed { i, value ->
            OutlinedTextField(
                value = value,
                onValueChange = { numbers[i] = it },
                leadingIcon = { Icon(icon, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { numbers.removeAt(i) }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove)) }
                },
                singleLine = true,
                keyboardOptions = doneKeyboard(KeyboardType.Phone),
                keyboardActions = doneActions(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(onClick = { numbers.add("") }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.contact_add_number), modifier = Modifier.padding(start = 6.dp))
        }
    }
}
