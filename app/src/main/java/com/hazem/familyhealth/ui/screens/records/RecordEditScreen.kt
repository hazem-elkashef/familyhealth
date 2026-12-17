package com.hazem.familyhealth.ui.screens.records

import androidx.compose.foundation.text.KeyboardActions
import com.hazem.familyhealth.ui.components.multiLineKeyboard
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.ui.platform.LocalContext
import com.hazem.familyhealth.FamilyHealthApp
import com.hazem.familyhealth.data.directory.Phones
import com.hazem.familyhealth.ui.util.ContactsLoader
import com.hazem.familyhealth.ui.util.PhoneContact
import com.hazem.familyhealth.ui.components.ContactsPickerSheet
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.FieldKeys
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.DateField
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.components.TagInput
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.records.AttachmentThumb
import com.hazem.familyhealth.ui.records.choiceLabel
import com.hazem.familyhealth.ui.records.displayLabel
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.formatDate
import com.hazem.familyhealth.ui.records.tint
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditScreen(
    recordId: Long,
    memberId: Long,
    categoryId: Long,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    onOpenFile: (fileName: String, mimeType: String, displayName: String) -> Unit,
) {
    val vm = appViewModel(key = "record-edit-$recordId-$memberId-$categoryId") {
        RecordEditViewModel(it.recordsRepository, it.familyRepository, it.attachmentStorage, recordId, memberId, categoryId)
    }
    val context = LocalContext.current
    val app = context.applicationContext as FamilyHealthApp
    val allTags by vm.allTags.collectAsStateWithLifecycle()
    val category = vm.category
    val tint = category?.tint() ?: MaterialTheme.colorScheme.primary

    // Which attachment field the pickers are adding to
    var targetField by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var confirmRemove by remember { mutableStateOf<FormAttachment?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        app.appLock.endExternalFlow()
        val uri = pendingCameraUri
        val field = targetField
        if (ok && uri != null && field != null) vm.import(field, listOf(uri))
        pendingCameraUri = null
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        app.appLock.endExternalFlow()
        targetField?.let { vm.import(it, uris) }
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        app.appLock.endExternalFlow()
        targetField?.let { vm.import(it, uris) }
    }
    var showSourceSheet by rememberSaveable { mutableStateOf(false) }

    // خانة الرقم اللي المستخدم داس جنبها «من جهات الاتصال»
    var pickingPhoneField by rememberSaveable { mutableStateOf<String?>(null) }
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var showContactsSheet by remember { mutableStateOf(false) }
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        app.appLock.endExternalFlow()
        if (granted) {
            contacts = ContactsLoader.load(context)
            showContactsSheet = true
        } else {
            // مرفوض: التطبيق يكمل عادي والرقم يُكتب بالإيد
            vm.formError = "contact_no_permission"
            pickingPhoneField = null
        }
    }
    fun pickContact(fieldKey: String) {
        pickingPhoneField = fieldKey
        vm.formError = null
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            contacts = ContactsLoader.load(context)
            showContactsSheet = true
        } else {
            app.appLock.beginExternalFlow()
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    if (showContactsSheet) {
        ContactsPickerSheet(
            contacts = contacts,
            onPick = { picked ->
                val key = pickingPhoneField
                if (key != null) {
                    vm.values[key] = Phones.normalize(picked.phone)
                    // اسم الجهة يملا خانة الاسم المرتبطة لو فاضية، من غير ما يكتب فوق اسم كتبه المستخدم
                    vm.fields.firstOrNull { it.key == key }?.contactNameKey?.let { nameKey ->
                        if (vm.values[nameKey].isNullOrBlank()) vm.values[nameKey] = picked.name
                    }
                }
                showContactsSheet = false
                pickingPhoneField = null
            },
            onDismiss = { showContactsSheet = false; pickingPhoneField = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        val name = category?.displayName().orEmpty()
                        Text(
                            stringResource(if (vm.isEditing) R.string.record_edit_title else R.string.record_add_title, name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        vm.member?.let {
                            Text(it.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    vm.member?.let { MemberAvatar(it.photoFileName, it.relationType, size = 36.dp, modifier = Modifier.padding(end = 12.dp)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                // كل الشريط بيتحرك مع الكيبورد، والنص المساعد بيلفّ على أكتر من سطر بدل ما يتقطع
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    vm.formError?.let { key ->
                        Text(
                            text = stringResource(visitErrorRes(key)),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 2.dp),
                        )
                    }
                    Button(
                        onClick = { vm.save(onSaved) },
                        enabled = !vm.loading && !vm.saving && vm.importing == 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                    when {
                        vm.saving -> CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        vm.importing > 0 -> Text(stringResource(R.string.attachments_processing))
                        else -> Text(stringResource(if (vm.isEditing) R.string.action_save_changes else R.string.action_save), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (vm.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Date always comes first; defaults to today
            DateField(
                label = stringResource(R.string.field_date),
                date = vm.date,
                onDateChange = { vm.date = it },
            )

            vm.fields.forEach { field ->
                when (field.type) {
                    FieldType.ATTACHMENTS -> AttachmentField(
                        label = field.displayLabel(),
                        items = vm.attachments.filter { it.fieldKey == field.key },
                        tint = tint,
                        onAdd = { targetField = field.key; showSourceSheet = true },
                        onOpen = { onOpenFile(it.fileName, it.mimeType, it.displayName) },
                        onRemove = { confirmRemove = it },
                    )
                    FieldType.CHOICE -> ChoiceField(field, vm.values[field.key]) { vm.values[field.key] = it }
                    FieldType.DATE -> DateField(
                        label = field.displayLabel(),
                        date = vm.values[field.key]?.toLongOrNull()?.let(LocalDate::ofEpochDay),
                        onDateChange = { vm.values[field.key] = it.toEpochDay().toString() },
                    )
                    FieldType.PHONE, FieldType.WHATSAPP -> PhoneListField(
                        field = field,
                        value = vm.values[field.key].orEmpty(),
                        onChange = { vm.values[field.key] = it },
                        onPickContact = if (field.contactNameKey != null) {
                            { pickContact(field.key) }
                        } else null,
                    )
                    else -> TextFieldFor(field, vm.values[field.key].orEmpty()) { vm.values[field.key] = it }
                }
                // Pharmacy: a prescription from a visit can be linked to that visit
                if (vm.isPharmacy && field.key == FieldKeys.RX_SOURCE && vm.values[field.key] == FieldKeys.RX_FROM_VISIT) {
                    VisitLinkField(vm)
                }
            }

            // Files whose field no longer exists in this category (e.g. moved from another one)
            val knownKeys = vm.fields.map { it.key }.toSet()
            val orphans = vm.attachments.filter { it.fieldKey !in knownKeys }
            if (orphans.isNotEmpty()) {
                AttachmentField(
                    label = stringResource(R.string.attachments_other),
                    items = orphans,
                    tint = tint,
                    onAdd = null,
                    onOpen = { onOpenFile(it.fileName, it.mimeType, it.displayName) },
                    onRemove = { confirmRemove = it },
                )
            }
            if (vm.importError) {
                Text(stringResource(R.string.attachment_import_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            SectionLabel(stringResource(R.string.tags_title))
            Text(stringResource(R.string.tags_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagInput(tags = vm.tags, allTags = allTags, onAdd = vm::addTag, onRemove = { vm.tags.remove(it) })
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSourceSheet) {
        AttachmentSourceSheet(
            onCamera = {
                showSourceSheet = false
                val uri = vm.newCameraUri()
                pendingCameraUri = uri
                try { app.appLock.beginExternalFlow(); cameraLauncher.launch(uri) } catch (_: ActivityNotFoundException) { app.appLock.endExternalFlow(); vm.importError = true }
            },
            onGallery = {
                showSourceSheet = false
                app.appLock.beginExternalFlow()
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onFile = {
                showSourceSheet = false
                app.appLock.beginExternalFlow()
                fileLauncher.launch(arrayOf("application/pdf", "image/*"))
            },
            onDismiss = { showSourceSheet = false },
        )
    }

    confirmRemove?.let { item ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.attachment_delete_title),
            message = stringResource(R.string.attachment_delete_message, item.displayName),
            onConfirm = { vm.removeAttachment(item); confirmRemove = null },
            onDismiss = { confirmRemove = null },
        )
    }
}

@Composable
private fun TextFieldFor(field: CategoryField, value: String, onChange: (String) -> Unit) {
    val (keyboard, icon) = when (field.type) {
        FieldType.PHONE -> KeyboardType.Phone to Icons.Outlined.Call
        FieldType.WHATSAPP -> KeyboardType.Phone to Icons.AutoMirrored.Outlined.Chat
        FieldType.NUMBER -> KeyboardType.Decimal to null
        else -> KeyboardType.Text to null
    }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(field.displayLabel()) },
        singleLine = field.type != FieldType.MULTILINE,
        minLines = if (field.type == FieldType.MULTILINE) 2 else 1,
        leadingIcon = if (icon != null) { { Icon(icon, contentDescription = null) } } else null,
        keyboardOptions = if (field.type == FieldType.MULTILINE) multiLineKeyboard() else doneKeyboard(keyboard),
        keyboardActions = if (field.type == FieldType.MULTILINE) KeyboardActions.Default else doneActions(),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Several numbers in one phone field (stored one per line), with "+ Add another number". */
@Composable
private fun PhoneListField(
    field: CategoryField,
    value: String,
    onChange: (String) -> Unit,
    onPickContact: (() -> Unit)? = null,
) {
    val lines = value.split('\n').ifEmpty { listOf("") }
    val icon = if (field.type == FieldType.WHATSAPP) Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Call
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEachIndexed { i, number ->
            OutlinedTextField(
                value = number,
                onValueChange = { new -> onChange(lines.toMutableList().also { it[i] = new.replace("\n", "") }.joinToString("\n")) },
                label = { Text(if (i == 0) field.displayLabel() else "${field.displayLabel()} (${i + 1})") },
                leadingIcon = { Icon(icon, contentDescription = null) },
                trailingIcon = when {
                    // أول سطر: زرار جهات الاتصال (لو الخانة ليها اسم مرتبط) وزرار الحذف لو فيه أكتر من سطر
                    i == 0 && onPickContact != null -> {
                        {
                            Row {
                                IconButton(onClick = onPickContact) {
                                    Icon(Icons.Outlined.Contacts, contentDescription = stringResource(R.string.contact_from_contacts))
                                }
                                if (lines.size > 1) {
                                    IconButton(onClick = { onChange(lines.toMutableList().also { it.removeAt(i) }.joinToString("\n")) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove))
                                    }
                                }
                            }
                        }
                    }
                    lines.size > 1 -> {
                        {
                            IconButton(onClick = { onChange(lines.toMutableList().also { it.removeAt(i) }.joinToString("\n")) }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove))
                            }
                        }
                    }
                    else -> null
                },
                singleLine = true,
                keyboardOptions = doneKeyboard(KeyboardType.Phone),
                keyboardActions = doneActions(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(onClick = { onChange(lines.joinToString("\n") + "\n") }, enabled = lines.last().isNotBlank()) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.contact_add_number))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceField(field: CategoryField, selected: String?, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(field.displayLabel())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            field.options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(choiceLabel(option)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitLinkField(vm: RecordEditViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val options = vm.visitOptions
    val selected = options.firstOrNull { it.id == vm.linkedRecordId }
    val visitName = stringResource(R.string.category_visit)
    val selectedText = if (selected != null) "${formatDate(selected.dateEpochDay)} · ${visitTitle(selected.fieldValues, visitName)}"
        else stringResource(if (options.isEmpty()) R.string.link_no_visits else R.string.link_none)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (options.isNotEmpty()) expanded = it }) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            enabled = options.isNotEmpty(),
            label = { Text(stringResource(R.string.link_to_visit)) },
            leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.link_none)) }, onClick = { vm.linkedRecordId = null; expanded = false })
            options.forEach { row ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(visitTitle(row.fieldValues, visitName), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatDate(row.dateEpochDay), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = { vm.linkedRecordId = row.id; expanded = false },
                )
            }
        }
    }
}

/** "ENT visit · Dr. Ahmed" for a visit record. */
fun visitTitle(values: Map<String, String>, fallback: String): String =
    listOfNotNull(values[FieldKeys.VISIT_TYPE], values[FieldKeys.DOCTOR_NAME])
        .map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { fallback }

/** A group of attachments with a + tile; every new file can be followed by another. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentField(
    label: String,
    items: List<FormAttachment>,
    tint: Color,
    onAdd: (() -> Unit)?,
    onOpen: (FormAttachment) -> Unit,
    onRemove: ((FormAttachment) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { item ->
                Box(Modifier.size(92.dp)) {
                    AttachmentThumb(
                        fileName = item.fileName,
                        mimeType = item.mimeType,
                        displayName = item.displayName,
                        size = 88.dp,
                        modifier = Modifier.align(Alignment.BottomStart).clickable { onOpen(item) },
                    )
                    if (onRemove != null) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(26.dp)
                                .background(MaterialTheme.colorScheme.error, CircleShape)
                                .clickable { onRemove(item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            if (onAdd != null) {
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .size(88.dp)
                        .border(2.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .background(tint.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
                        Text(stringResource(R.string.action_add), style = MaterialTheme.typography.labelMedium, color = tint)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachmentSourceSheet(onCamera: () -> Unit, onGallery: () -> Unit, onFile: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Text(stringResource(R.string.attachment_add_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            SourceOption(Icons.Outlined.PhotoCamera, stringResource(R.string.photo_from_camera), onCamera)
            SourceOption(Icons.Outlined.PhotoLibrary, stringResource(R.string.photo_from_gallery), onGallery)
            SourceOption(Icons.Outlined.FolderOpen, stringResource(R.string.attachment_from_files), onFile)
        }
    }
}

@Composable
private fun SourceOption(icon: ImageVector, text: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(text) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
    )
}

/** مفتاح رسالة التحقق ← معرّف النص المترجم. */
private fun visitErrorRes(key: String): Int = when (key) {
    "visit_need_doctor_name" -> R.string.visit_need_doctor_name
    "visit_need_doctor_phone" -> R.string.visit_need_doctor_phone
    "visit_need_hospital_name" -> R.string.visit_need_hospital_name
    "visit_need_hospital_phone" -> R.string.visit_need_hospital_phone
    "contact_read_failed" -> R.string.contact_read_failed
    "contact_no_permission" -> R.string.contact_no_permission
    else -> R.string.visit_need_place
}
