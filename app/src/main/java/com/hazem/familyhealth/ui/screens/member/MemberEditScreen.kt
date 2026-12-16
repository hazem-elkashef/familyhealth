package com.hazem.familyhealth.ui.screens.member

import com.hazem.familyhealth.ui.components.multiLineKeyboard
import com.hazem.familyhealth.ui.components.doneActions
import com.hazem.familyhealth.ui.components.doneKeyboard
import com.hazem.familyhealth.data.family.birthDate
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.data.family.ProfileFieldType
import com.hazem.familyhealth.ui.components.DateField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.BloodType
import com.hazem.familyhealth.data.family.Relation
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.ageLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditScreen(
    memberId: Long,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    onEditFields: () -> Unit,
) {
    val vm = appViewModel(key = "member-edit-$memberId") {
        MemberEditViewModel(it.familyRepository, it.photoStorage, memberId)
    }

    var showPhotoOptions by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) vm.importPhoto(uri)
        pendingCameraUri = null
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.importPhoto(uri)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (vm.isEditing) R.string.member_edit_title else R.string.member_add_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = { vm.save(onSaved) },
                    enabled = !vm.loading && !vm.saving && !vm.importingPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    if (vm.saving) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(if (vm.isEditing) R.string.action_save_changes else R.string.action_save), style = MaterialTheme.typography.titleMedium)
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
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---- Photo ----
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp)
                    .size(112.dp)
                    .clickable(onClickLabel = stringResource(R.string.member_photo_change)) { showPhotoOptions = true },
            ) {
                MemberAvatar(vm.photoFileName, vm.relation, size = 112.dp)
                if (vm.importingPhoto) {
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(32.dp), color = Color.White, strokeWidth = 3.dp)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
            if (vm.photoError) {
                Text(
                    stringResource(R.string.member_photo_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            // ---- Name ----
            OutlinedTextField(
                value = vm.name,
                onValueChange = { vm.name = it },
                label = { Text(stringResource(R.string.member_name)) },
                isError = vm.nameError,
                supportingText = if (vm.nameError) {{ Text(stringResource(R.string.member_name_required)) }} else null,
                singleLine = true,
                keyboardOptions = doneKeyboard(capitalization = KeyboardCapitalization.Words),
                keyboardActions = doneActions(),
                modifier = Modifier.fillMaxWidth(),
            )

            // ---- Relation ----
            RelationDropdown(selected = vm.relation, onSelected = { vm.relation = it })
            if (vm.relation == Relation.OTHER) {
                OutlinedTextField(
                    value = vm.customRelation,
                    onValueChange = { vm.customRelation = it },
                    label = { Text(stringResource(R.string.member_custom_relation)) },
                    singleLine = true,
                    keyboardOptions = doneKeyboard(),
                    keyboardActions = doneActions(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // ---- Birth date (age is shown, never typed) ----
            val locale = LocalConfiguration.current.locales[0]
            val dateText = vm.birthDate?.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)).orEmpty()
            Box {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.member_birth_date)) },
                    trailingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                    isError = vm.birthDateError,
                    supportingText = {
                        val date = vm.birthDate
                        when {
                            vm.birthDateError -> Text(stringResource(R.string.member_birth_date_required))
                            date != null -> Text(stringResource(R.string.member_age_value, ageLabel(date)))
                            else -> Text(stringResource(R.string.member_birth_date_hint))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                // The read-only field doesn't receive clicks itself
                Box(
                    Modifier
                        .matchParentSize()
                        .padding(bottom = 22.dp)
                        .clickable { showDatePicker = true },
                )
            }

            // ---- Blood type ----
            FieldTitle(stringResource(R.string.member_blood_type))
            BloodTypePicker(selected = vm.bloodType, onSelected = { vm.bloodType = it })

            // ---- Allergies / chronic conditions ----
            FieldTitle(stringResource(R.string.member_allergies))
            ChipListInput(
                items = vm.allergies,
                placeholder = stringResource(R.string.member_allergies_hint),
                onAdd = vm::addAllergy,
                onRemove = { vm.allergies.remove(it) },
                accent = MaterialTheme.colorScheme.error,
            )
            FieldTitle(stringResource(R.string.member_chronic))
            ChipListInput(
                items = vm.chronicConditions,
                placeholder = stringResource(R.string.member_chronic_hint),
                onAdd = vm::addChronic,
                onRemove = { vm.chronicConditions.remove(it) },
                accent = MaterialTheme.colorScheme.tertiary,
            )

            // ---- The user's own profile fields ----
            val extra by vm.profileFields.collectAsStateWithLifecycle()
            extra.forEach { f ->
                when (f.type) {
                    ProfileFieldType.DATE -> DateField(
                        label = f.label,
                        date = vm.extraValues[f.key]?.toLongOrNull()?.let(LocalDate::ofEpochDay),
                        onDateChange = { vm.extraValues[f.key] = it.toEpochDay().toString() },
                    )
                    else -> OutlinedTextField(
                        value = vm.extraValues[f.key].orEmpty(),
                        onValueChange = { vm.extraValues[f.key] = it },
                        label = { Text(f.label) },
                        singleLine = f.type != ProfileFieldType.MULTILINE,
                        minLines = if (f.type == ProfileFieldType.MULTILINE) 2 else 1,
                        keyboardOptions = when (f.type) {
                            ProfileFieldType.MULTILINE -> multiLineKeyboard()
                            ProfileFieldType.NUMBER -> doneKeyboard(KeyboardType.Decimal)
                            ProfileFieldType.PHONE -> doneKeyboard(KeyboardType.Phone)
                            else -> doneKeyboard()
                        },
                        keyboardActions = if (f.type == ProfileFieldType.MULTILINE) KeyboardActions.Default else doneActions(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            TextButton(onClick = onEditFields) {
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.profile_fields_customize))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showPhotoOptions) {
        PhotoOptionsSheet(
            hasPhoto = vm.photoFileName != null,
            onCamera = {
                showPhotoOptions = false
                val uri = vm.newCameraUri()
                pendingCameraUri = uri
                try { cameraLauncher.launch(uri) } catch (_: ActivityNotFoundException) { vm.photoError = true }
            },
            onGallery = {
                showPhotoOptions = false
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemove = {
                showPhotoOptions = false
                vm.removePhoto()
            },
            onDismiss = { showPhotoOptions = false },
        )
    }

    if (showDatePicker) {
        BirthDatePickerDialog(
            initial = vm.birthDate,
            onPicked = { vm.birthDate = it; showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun FieldTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 4.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RelationDropdown(selected: Relation, onSelected: (Relation) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.labelRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.member_relation)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Relation.entries.forEach { relation ->
                DropdownMenuItem(
                    text = { Text(stringResource(relation.labelRes)) },
                    onClick = { onSelected(relation); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BloodTypePicker(selected: BloodType, onSelected: (BloodType) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BloodType.entries.forEach { type ->
            FilterChip(
                selected = type == selected,
                onClick = { onSelected(type) },
                label = { Text(type.label ?: stringResource(R.string.blood_unknown)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** Free-text list: type, press + (or Done) to add a chip; × removes it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipListInput(
    items: List<String>,
    placeholder: String,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    accent: Color,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val submit = {
        if (text.isNotBlank()) { onAdd(text); text = "" }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = doneKeyboard(),
            keyboardActions = doneActions { submit() },
            trailingIcon = {
                IconButton(onClick = submit, enabled = text.isNotBlank()) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (items.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    InputChip(
                        selected = false,
                        onClick = { onRemove(item) },
                        label = { Text(item) },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove), modifier = Modifier.size(18.dp))
                        },
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = accent.copy(alpha = 0.10f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = accent,
                        ),
                        border = null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoOptionsSheet(
    hasPhoto: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.member_photo_change),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            SheetOption(Icons.Outlined.PhotoCamera, stringResource(R.string.photo_from_camera), onCamera)
            SheetOption(Icons.Outlined.PhotoLibrary, stringResource(R.string.photo_from_gallery), onGallery)
            if (hasPhoto) {
                SheetOption(Icons.Outlined.DeleteOutline, stringResource(R.string.photo_remove), onRemove, MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SheetOption(icon: ImageVector, text: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.primary) {
    ListItem(
        headlineContent = { Text(text, color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface) },
        leadingContent = { Icon(icon, contentDescription = null, tint = tint) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDatePickerDialog(
    initial: LocalDate?,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        yearRange = 1900..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(today)
            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPicked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}
