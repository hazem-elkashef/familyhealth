package com.hazem.familyhealth.ui.screens.member

import com.hazem.familyhealth.data.family.birthDate
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.family.bloodTypeValue
import com.hazem.familyhealth.data.family.firstName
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.ProfileField
import com.hazem.familyhealth.data.family.ProfileFieldType
import com.hazem.familyhealth.data.family.FamilyRepository
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.records.CategoryChips
import com.hazem.familyhealth.ui.records.RecordCard
import com.hazem.familyhealth.ui.records.rememberLookups
import com.hazem.familyhealth.ui.appContainer
import androidx.compose.foundation.lazy.items
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.EmptyState
import com.hazem.familyhealth.ui.components.PeriodFilter
import com.hazem.familyhealth.ui.components.PeriodPreset
import com.hazem.familyhealth.ui.components.contains
import com.hazem.familyhealth.ui.components.range
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.ageLabel
import com.hazem.familyhealth.ui.family.relationLabel
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

sealed interface ProfileState {
    data object Loading : ProfileState
    data object Missing : ProfileState
    data class Loaded(val member: FamilyMember) : ProfileState
}

class MemberProfileViewModel(
    private val repository: FamilyRepository,
    memberId: Long,
) : ViewModel() {
    val state: StateFlow<ProfileState> = repository.member(memberId)
        .map { m -> if (m == null) ProfileState.Missing else ProfileState.Loaded(m) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileState.Loading)

    /** After deleting, the member flow emits Missing and the screen closes itself. */
    fun delete(member: FamilyMember) {
        viewModelScope.launch { repository.delete(member) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileScreen(
    memberId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddRecord: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onExport: () -> Unit,
) {
    val app = appContainer()
    val recordsFlow = remember(memberId) { app.recordsRepository.forMember(memberId) }
    val records by recordsFlow.collectAsStateWithLifecycle(initialValue = null)
    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val lookups = rememberLookups()
    val profileFields by app.familyRepository.profileFields.collectAsStateWithLifecycle(initialValue = emptyList())
    val vm = appViewModel(key = "member-profile-$memberId") { MemberProfileViewModel(it.familyRepository, memberId) }
    val state by vm.state.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf<Long?>(null) }
    var period by rememberSaveable { mutableStateOf(PeriodPreset.ALL) }
    var customFrom by rememberSaveable { mutableStateOf<java.time.LocalDate?>(java.time.LocalDate.now().minusMonths(3)) }
    var customTo by rememberSaveable { mutableStateOf<java.time.LocalDate?>(java.time.LocalDate.now()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    // Member deleted (here or elsewhere): leave the screen once
    var closed by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        if (state is ProfileState.Missing && !closed) { closed = true; onBack() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.member_profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state is ProfileState.Loaded) {
                        IconButton(onClick = onExport) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = stringResource(R.string.report_screen_title))
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.member_edit_data))
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more))
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.member_delete), color = MaterialTheme.colorScheme.error) },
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
        floatingActionButton = {
            if (state is ProfileState.Loaded) {
                FloatingActionButton(
                    onClick = onAddRecord,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_record), modifier = Modifier.size(30.dp))
                }
            }
        },
    ) { padding ->
        val member = (state as? ProfileState.Loaded)?.member
        if (member == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ProfileHeader(member) }
            item { MedicalInfoCard(member, profileFields) }
            item {
                Text(
                    stringResource(R.string.member_records_section),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
            }
            item {
                // Counts per category for this member only
                val counts = records.orEmpty().groupingBy { it.categoryId }.eachCount()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryChips(categories = categories, selectedId = filter, onSelected = { filter = it }, counts = counts)
                    PeriodFilter(
                        preset = period,
                        onPreset = { period = it },
                        customFrom = customFrom,
                        customTo = customTo,
                        onCustomFrom = { customFrom = it },
                        onCustomTo = { customTo = it },
                    )
                }
            }
            val range = period.range(customFrom, customTo)
            val rows = records?.filter { (filter == null || it.categoryId == filter) && range.contains(it.dateEpochDay) }
            when {
                rows == null -> Unit
                rows.isEmpty() -> item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = stringResource(R.string.home_no_records_title),
                        body = stringResource(R.string.member_no_records_body, member.firstName),
                    )
                }
                else -> items(rows, key = { it.id }) { row ->
                    RecordCard(
                        row = row,
                        lookups = lookups,
                        onClick = { onOpenRecord(row.id) },
                        showMember = false,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        if (confirmDelete) {
            ConfirmDeleteDialog(
                title = stringResource(R.string.member_delete_title),
                message = stringResource(R.string.member_delete_message, member.name),
                onConfirm = { confirmDelete = false; vm.delete(member) },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

@Composable
private fun ProfileHeader(member: FamilyMember) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MemberAvatar(member.photoFileName, member.relationType, size = 104.dp)
        Text(
            member.name,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
        )
        Text(relationLabel(member), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedicalInfoCard(member: FamilyMember, extraFields: List<ProfileField>) {
    val locale = LocalConfiguration.current.locales[0]
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoTile(
                    icon = Icons.Outlined.Cake,
                    title = stringResource(R.string.member_age),
                    value = ageLabel(member.birthDate),
                    caption = member.birthDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                InfoTile(
                    icon = Icons.Outlined.Bloodtype,
                    title = stringResource(R.string.member_blood_type),
                    value = member.bloodTypeValue.label ?: stringResource(R.string.blood_unknown),
                    caption = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ChipSection(Icons.Outlined.WarningAmber, stringResource(R.string.member_allergies), member.allergies, MaterialTheme.colorScheme.error)
            ChipSection(Icons.Outlined.HealthAndSafety, stringResource(R.string.member_chronic), member.chronicConditions, FamilyHealthTheme.extended.warning)
            // The user's own fields (only those with a value)
            val filled = extraFields.filter { !member.extraValues[it.key].isNullOrBlank() }
            if (filled.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                filled.forEach { f ->
                    val raw = member.extraValues[f.key].orEmpty()
                    val value = if (f.type == ProfileFieldType.DATE) {
                        raw.toLongOrNull()?.let { java.time.LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)) } ?: raw
                    } else raw
                    Column {
                        Text(f.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTile(icon: ImageVector, title: String, value: String, caption: String?, tint: Color, modifier: Modifier) {
    Surface(modifier = modifier, color = tint.copy(alpha = 0.08f), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSection(icon: ImageVector, title: String, items: List<String>, tint: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        if (items.isEmpty()) {
            Text(stringResource(R.string.none_recorded), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    Surface(color = tint.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                        Text(item, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }
}
