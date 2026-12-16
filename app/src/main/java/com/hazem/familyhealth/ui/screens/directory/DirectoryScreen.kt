package com.hazem.familyhealth.ui.screens.directory

import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.directory.ContactType
import com.hazem.familyhealth.data.directory.DirectoryEntry
import com.hazem.familyhealth.data.directory.Phones
import com.hazem.familyhealth.data.family.firstName
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.EmptyState
import com.hazem.familyhealth.ui.components.IconBadge
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.records.Lookups
import com.hazem.familyhealth.ui.records.formatDate
import com.hazem.familyhealth.ui.records.rememberLookups
import com.hazem.familyhealth.ui.util.Intents
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WhatsAppGreen = Color(0xFF128C7E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    onAddContact: () -> Unit,
    onEditContact: (Long) -> Unit,
    onSaveEntry: (DirectoryEntry) -> Unit,
) {
    val app = appContainer()
    val entries by app.directoryRepository.entries.collectAsStateWithLifecycle(initialValue = null)
    val lookups = rememberLookups()
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<ContactType?>(null) }
    var openedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    // One number: dial straight away. Several: open the card to choose.
    val call: (DirectoryEntry) -> Unit = { entry ->
        val numbers = (entry.phones + entry.whatsapps).distinctBy(Phones::key)
        if (numbers.size == 1) Intents.dial(context, numbers.first()) else openedKey = entry.key
    }

    var showExport by remember { mutableStateOf(false) }
    val all = entries.orEmpty()
    val q = query.trim()
    val shown = all.filter { e ->
        (typeFilter == null || e.type == typeFilter) &&
            (q.isEmpty() || e.name.contains(q, ignoreCase = true) || e.specialty?.contains(q, ignoreCase = true) == true ||
                (e.phones + e.whatsapps).any { Phones.key(it).contains(q.filter(Char::isDigit).ifEmpty { "\u0000" }) })
    }
    val typesPresent = ContactType.entries.filter { t -> all.any { it.type == t } }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.directory_title)) },
            actions = {
                if (all.isNotEmpty()) {
                    IconButton(onClick = { showExport = true }) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.directory_export))
                    }
                }
                IconButton(onClick = onAddContact) {
                    Icon(Icons.Outlined.PersonAddAlt, contentDescription = stringResource(R.string.directory_add_contact))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        if (all.isNotEmpty()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text(stringResource(R.string.directory_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) { { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = null) } } } else null,
                singleLine = true,
                keyboardOptions = doneKeyboard(),
                keyboardActions = doneActions(),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            if (typesPresent.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text(stringResource(R.string.filter_all)) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                        )
                    }
                    items(typesPresent, key = { it.name }) { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = t },
                            label = { Text(t.pluralLabel()) },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary, selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary),
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(10.dp))
            }
        }

        when {
            entries == null -> Unit
            all.isEmpty() -> EmptyState(
                icon = Icons.Outlined.ContactPhone,
                title = stringResource(R.string.directory_empty_title),
                body = stringResource(R.string.directory_empty_body),
                actionLabel = stringResource(R.string.directory_add_contact),
                actionIcon = Icons.Outlined.PersonAddAlt,
                onAction = onAddContact,
                modifier = Modifier.padding(top = 24.dp),
            )
            shown.isEmpty() -> Text(
                stringResource(R.string.directory_no_results),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shown, key = { it.key }) { entry ->
                    DirectoryCard(
                        entry = entry,
                        lookups = lookups,
                        onClick = { openedKey = entry.key },
                        onCall = { call(entry) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    if (showExport) {
        ExportDialog(entries = all, lookups = lookups, onDismiss = { showExport = false })
    }

    // Details sheet (looked up by key so it follows live updates)
    all.firstOrNull { it.key == openedKey }?.let { entry ->
        ContactSheet(
            entry = entry,
            lookups = lookups,
            onDismiss = { openedKey = null },
            onEdit = { id -> openedKey = null; onEditContact(id) },
            onSaveEntry = { openedKey = null; onSaveEntry(entry) },
        )
    }
}

@Composable
private fun DirectoryCard(
    entry: DirectoryEntry,
    lookups: Lookups,
    onClick: () -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tint = entry.type.tint()
    val waNumber = entry.whatsapps.firstOrNull() ?: entry.phones.firstOrNull(Phones::looksLikeMobile)
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = entry.type.icon, tint = tint, size = 46.dp, iconSize = 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.displayName(lookups), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(entry.type.label(), entry.specialty).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val source = entry.sourceLine(lookups)
                Text(
                    source ?: stringResource(R.string.directory_manual),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (waNumber != null) {
                FilledTonalIconButton(
                    onClick = { Intents.whatsApp(context, waNumber) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF25D366).copy(alpha = 0.18f), contentColor = WhatsAppGreen),
                ) { Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(R.string.action_whatsapp)) }
            }
            if (entry.phones.isNotEmpty() || entry.whatsapps.isNotEmpty()) {
                FilledTonalIconButton(onClick = onCall) {
                    Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.action_call))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ContactSheet(
    entry: DirectoryEntry,
    lookups: Lookups,
    onDismiss: () -> Unit,
    onEdit: (Long) -> Unit,
    onSaveEntry: () -> Unit,
) {
    val context = LocalContext.current
    val app = appContainer()
    var confirmDelete by remember { mutableStateOf(false) }
    val name = entry.displayName(lookups)
    val shareText = entry.shareText(lookups)
    val tint = entry.type.tint()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = entry.type.icon, tint = tint, size = 56.dp, iconSize = 30.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    Text(listOfNotNull(entry.type.label(), entry.specialty).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = tint)
                }
            }

            // Numbers
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    val rows = entry.phones.map { it to false } + entry.whatsapps.filter { w -> entry.phones.none { Phones.key(it) == Phones.key(w) } }.map { it to true }
                    rows.forEachIndexed { i, (number, isWa) ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(number, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(if (isWa) R.string.action_whatsapp else R.string.field_phone),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isWa || Phones.looksLikeMobile(number) || entry.whatsapps.any { Phones.key(it) == Phones.key(number) }) {
                                FilledTonalIconButton(
                                    onClick = { Intents.whatsApp(context, number) },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF25D366).copy(alpha = 0.18f), contentColor = WhatsAppGreen),
                                ) { Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(R.string.action_whatsapp)) }
                            }
                            FilledTonalIconButton(onClick = { Intents.dial(context, number) }) {
                                Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.action_call))
                            }
                        }
                    }
                    if (rows.isEmpty()) {
                        Text(stringResource(R.string.directory_no_numbers), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }

            // Who in the family dealt with them, and when
            if (entry.memberIds.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.directory_members), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.memberIds.mapNotNull { lookups.members[it] }.forEach { m ->
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)) {
                                Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MemberAvatar(m.photoFileName, m.relationType, size = 26.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(m.firstName, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                    entry.lastDateEpochDay?.let {
                        Text(
                            stringResource(R.string.directory_last_visit, formatDate(it, "d MMMM yyyy")) + " · " +
                                pluralStringResource(R.plurals.records_count, entry.recordIds.size, entry.recordIds.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            entry.notes?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }

            // Actions
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { Intents.share(context, name, shareText, emptyList()) }) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share))
                }
                OutlinedButton(onClick = { Intents.saveToPhoneContacts(context, name, (entry.phones + entry.whatsapps).distinctBy(Phones::key), entry.specialty) }) {
                    Icon(Icons.Outlined.PersonAddAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.directory_save_to_phone))
                }
                val manual = entry.manual
                if (manual != null) {
                    OutlinedButton(onClick = { onEdit(manual.id) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_edit))
                    }
                    OutlinedButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    // Collected from records: let the user complete it (name, extra numbers, notes)
                    OutlinedButton(onClick = onSaveEntry) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.directory_complete_contact))
                    }
                }
            }
        }
    }

    val manual = entry.manual
    if (confirmDelete && manual != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.contact_delete_title),
            message = stringResource(R.string.contact_delete_message, manual.name),
            onConfirm = {
                confirmDelete = false
                // App scope: the sheet (and its scope) closes right away
                app.appScope.launch { app.directoryRepository.delete(manual) }
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}


/** Share the whole directory as a PDF or a CSV spreadsheet (Excel / Google Sheets). */
@Composable
private fun ExportDialog(entries: List<DirectoryEntry>, lookups: Lookups, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = appContainer()
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    // Turn every card into plain text now (labels and dates follow the app language)
    val rows = entries.map { e ->
        ExportRow(
            name = e.displayName(lookups),
            type = e.type.pluralLabel(),
            specialty = e.specialty.orEmpty(),
            phones = e.phones,
            whatsapps = e.whatsapps,
            members = e.memberIds.mapNotNull { lookups.members[it]?.name },
            lastVisit = e.lastDateEpochDay?.let { formatDate(it, "d MMMM yyyy") }.orEmpty(),
            notes = e.notes.orEmpty(),
        )
    }.sortedWith(compareBy({ it.type }, { it.name }))
    val title = stringResource(R.string.directory_title)

    fun export(pdf: Boolean) {
        working = true
        scope.launch {
            runCatching {
                val file = if (pdf) DirectoryExport.pdf(context, rows) else DirectoryExport.csv(context, rows)
                val uri = withContext(Dispatchers.IO) { app.attachmentStorage.shareUri(file, file.name) }
                Intents.share(context, title, null, listOf(uri), if (pdf) "application/pdf" else "text/csv")
            }
            working = false
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        icon = { Icon(Icons.Outlined.Share, contentDescription = null) },
        title = { Text(stringResource(R.string.directory_export)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(pluralStringResource(R.plurals.contacts_count, rows.size, rows.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (working) {
                    CircularProgressIndicator(Modifier.size(28.dp).align(Alignment.CenterHorizontally))
                } else {
                    FilledTonalButton(onClick = { export(pdf = true) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.export_pdf))
                    }
                    FilledTonalButton(onClick = { export(pdf = false) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.export_csv))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss, enabled = !working) { Text(stringResource(R.string.action_cancel)) } },
    )
}
