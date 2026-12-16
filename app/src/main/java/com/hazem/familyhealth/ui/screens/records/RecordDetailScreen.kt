package com.hazem.familyhealth.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.records.Attachment
import com.hazem.familyhealth.data.directory.Phones
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.data.records.RecordsRepository
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.records.AttachmentThumb
import com.hazem.familyhealth.ui.records.RecordCard
import com.hazem.familyhealth.ui.records.choiceLabel
import com.hazem.familyhealth.ui.records.displayLabel
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.formatDate
import com.hazem.familyhealth.ui.records.icon
import com.hazem.familyhealth.ui.records.recordTitle
import com.hazem.familyhealth.ui.records.rememberLookups
import com.hazem.familyhealth.ui.records.tint
import com.hazem.familyhealth.ui.util.Intents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RecordDetailViewModel(private val repo: RecordsRepository, recordId: Long) : ViewModel() {
    /** null = loading; Missing after delete. */
    val record: StateFlow<Result<MedicalRecord?>?> = repo.record(recordId)
        .map { Result.success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val attachments: StateFlow<List<Attachment>> = repo.attachments(recordId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Pharmacy records that dispensed this visit's prescription. */
    val linkedFrom: StateFlow<List<RecordRow>> = repo.linkedTo(recordId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val linkedVisit: StateFlow<MedicalRecord?> = repo.record(recordId)
        .flatMapLatest { r -> r?.linkedRecordId?.let { repo.record(it) } ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(record: MedicalRecord) {
        viewModelScope.launch { repo.deleteRecord(record) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordDetailScreen(
    recordId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenFile: (fileName: String, mimeType: String, displayName: String) -> Unit,
) {
    val vm = appViewModel(key = "record-$recordId") { RecordDetailViewModel(it.recordsRepository, recordId) }
    val result by vm.record.collectAsStateWithLifecycle()
    val attachments by vm.attachments.collectAsStateWithLifecycle()
    val linkedFrom by vm.linkedFrom.collectAsStateWithLifecycle()
    val linkedVisit by vm.linkedVisit.collectAsStateWithLifecycle()
    val lookups = rememberLookups()
    val context = LocalContext.current
    val storage = appContainer().attachmentStorage
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val record = result?.getOrNull()
    var closed by remember { mutableStateOf(false) }
    LaunchedEffect(result) {
        if (result != null && record == null && !closed) { closed = true; onBack() }
    }

    val category = record?.let { lookups.categories[it.categoryId] }
    val member = record?.let { lookups.members[it.memberId] }
    val fields = record?.let { lookups.fields[it.categoryId] }.orEmpty().filter { !it.isHidden }
    val tint = category?.tint() ?: MaterialTheme.colorScheme.primary
    val title = record?.let { recordTitle(it.fieldValues, category, lookups.fields[it.categoryId]) }.orEmpty()

    // Text version of the record, used when sharing
    val shareText = buildString {
        if (record != null) {
            appendLine("${category?.displayName().orEmpty()} — ${member?.name.orEmpty()}")
            appendLine("${stringResource(R.string.field_date)}: ${formatDate(record.dateEpochDay, "d MMMM yyyy")}")
            fields.filter { it.type != FieldType.ATTACHMENTS }.forEach { f ->
                val raw = record.fieldValues[f.key]?.takeIf { it.isNotBlank() }?.replace("\n", "، ") ?: return@forEach
                val shown = when (f.type) {
                    FieldType.CHOICE -> choiceLabel(raw)
                    FieldType.DATE -> raw.toLongOrNull()?.let { formatDate(it, "d MMMM yyyy") } ?: raw
                    else -> raw
                }
                appendLine("${f.displayLabel()}: $shown")
            }
            if (record.tags.isNotEmpty()) appendLine(record.tags.joinToString(" ") { "#$it" })
            append(stringResource(R.string.shared_from_app))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(category?.displayName().orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) }
                },
                actions = {
                    if (record != null) {
                        IconButton(onClick = {
                            scope.launch {
                                val uris = withContext(Dispatchers.IO) { attachments.map { storage.shareUri(it.fileName, it.displayName) } }
                                Intents.share(context, title.ifBlank { "FamilyHealth" }, shareText, uris)
                            }
                        }) { Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share)) }
                        IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit)) }
                        Box {
                            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more)) }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.record_delete), color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; confirmDelete = true },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        if (record == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---- Header ----
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = tint.copy(alpha = 0.14f), shape = RoundedCornerShape(16.dp), modifier = Modifier.size(56.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                category?.let { Icon(it.icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp)) }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(formatDate(record.dateEpochDay, "EEEE d MMMM yyyy"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            member?.let {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                    MemberAvatar(it.photoFileName, it.relationType, size = 24.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(it.name, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // ---- Fields ----
            val textFields = fields.filter { it.type != FieldType.ATTACHMENTS && !record.fieldValues[it.key].isNullOrBlank() }
            if (textFields.isNotEmpty()) {
                item {
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            // Phone fields can hold several numbers: one row (with call / WhatsApp) per number
                            val rows = textFields.flatMap { f ->
                                val v = record.fieldValues[f.key].orEmpty()
                                if (f.type == FieldType.PHONE || f.type == FieldType.WHATSAPP) Phones.split(v).map { f to it } else listOf(f to v)
                            }
                            rows.forEachIndexed { i, (f, raw) ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(f.displayLabel(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            when (f.type) {
                                                FieldType.CHOICE -> choiceLabel(raw)
                                                FieldType.DATE -> raw.toLongOrNull()?.let { formatDate(it, "d MMMM yyyy") } ?: raw
                                                else -> raw
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                    if (f.type == FieldType.PHONE || f.type == FieldType.WHATSAPP) {
                                        FilledTonalIconButton(onClick = { Intents.dial(context, raw) }) {
                                            Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.action_call))
                                        }
                                        FilledTonalIconButton(
                                            onClick = { Intents.whatsApp(context, raw) },
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color(0xFF25D366).copy(alpha = 0.18f), contentColor = Color(0xFF128C7E)),
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(R.string.action_whatsapp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---- Prescription links ----
            linkedVisit?.let { visit ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(stringResource(R.string.linked_visit))
                        RecordCard(row = visit.toRow(), lookups = lookups, onClick = { onOpenRecord(visit.id) }, showMember = false)
                    }
                }
            }
            if (category?.builtInKey == DefaultCategories.VISIT && linkedFrom.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.linked_pharmacy)) }
                linkedFrom.forEach { row ->
                    item(key = "linked-${row.id}") { RecordCard(row = row, lookups = lookups, onClick = { onOpenRecord(row.id) }, showMember = false) }
                }
            }

            // ---- Attachments, grouped by their field ----
            val attachmentFields = fields.filter { it.type == FieldType.ATTACHMENTS }
            val known = attachmentFields.map { it.key }.toSet()
            attachmentFields.forEach { f ->
                val group = attachments.filter { it.fieldKey == f.key }
                if (group.isNotEmpty()) item(key = "att-${f.key}") { AttachmentGroup(f.displayLabel(), group, onOpenFile) }
            }
            val others = attachments.filter { it.fieldKey !in known }
            if (others.isNotEmpty()) item(key = "att-others") { AttachmentGroup(stringResource(R.string.attachments_other), others, onOpenFile) }

            // ---- Tags ----
            if (record.tags.isNotEmpty()) {
                item {
                  Column {
                    SectionLabel(stringResource(R.string.tags_title))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        record.tags.forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { onOpenTag(tag) },
                            ) {
                                Text("#$tag", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                  }
                }
            }
        }

        if (confirmDelete) {
            ConfirmDeleteDialog(
                title = stringResource(R.string.record_delete_title),
                message = stringResource(R.string.record_delete_message),
                onConfirm = { confirmDelete = false; vm.delete(record) },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttachmentGroup(
    label: String,
    items: List<Attachment>,
    onOpenFile: (String, String, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("$label (${items.size})")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { a ->
                AttachmentThumb(
                    fileName = a.fileName,
                    mimeType = a.mimeType,
                    displayName = a.displayName,
                    size = 100.dp,
                    modifier = Modifier.clickable { onOpenFile(a.fileName, a.mimeType, a.displayName) },
                )
            }
        }
    }
}

private fun MedicalRecord.toRow() = RecordRow(
    id = id, memberId = memberId, categoryId = categoryId, dateEpochDay = dateEpochDay,
    fieldValues = fieldValues, tags = tags, linkedRecordId = linkedRecordId, attachmentCount = 0,
)
