package com.hazem.familyhealth.ui.screens.family

import com.hazem.familyhealth.data.family.birthDate
import com.hazem.familyhealth.data.family.relationType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.ui.res.pluralStringResource
import com.hazem.familyhealth.ui.appContainer
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.ui.appViewModel
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.ConfirmDeleteDialog
import com.hazem.familyhealth.ui.components.EmptyState
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.ageLabel
import com.hazem.familyhealth.ui.family.relationLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(
    onAddMember: () -> Unit,
    onOpenMember: (Long) -> Unit,
    onEditMember: (Long) -> Unit,
) {
    val vm = appViewModel { FamilyViewModel(it.familyRepository) }
    val members by vm.members.collectAsStateWithLifecycle()
    val recordCounts by appContainer().recordsRepository.memberCounts.collectAsStateWithLifecycle(initialValue = emptyMap())
    var editMode by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<FamilyMember?>(null) }
    val list = members.orEmpty()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.family_title, list.size)) },
            actions = {
                TextButton(onClick = { editMode = !editMode }, enabled = list.isNotEmpty() || editMode) {
                    Icon(if (editMode) Icons.Rounded.Check else Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (editMode) R.string.action_done else R.string.action_edit))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )

        when {
            members == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> {
                AddMemberButton(onAddMember)
                EmptyState(
                    icon = Icons.Outlined.FamilyRestroom,
                    title = stringResource(R.string.family_empty_title),
                    body = stringResource(R.string.family_empty_body),
                    modifier = Modifier.padding(top = 40.dp),
                )
            }
            else -> Column(Modifier.fillMaxSize()) {
                // Stays put while the member cards scroll under it.
                AddMemberButton(onAddMember, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp))
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                itemsIndexed(list, key = { _, m -> m.id }) { index, member ->
                    MemberCard(
                        member = member,
                        recordCount = recordCounts[member.id] ?: 0,
                        editMode = editMode,
                        canMoveUp = index > 0,
                        canMoveDown = index < list.lastIndex,
                        onClick = { onOpenMember(member.id) },
                        onEdit = { onEditMember(member.id) },
                        onDelete = { pendingDelete = member },
                        onMove = { vm.move(member, it) },
                        modifier = Modifier.animateItem(),
                    )
                }
                }
            }
        }
    }

    pendingDelete?.let { member ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.member_delete_title),
            message = stringResource(R.string.member_delete_message, member.name),
            onConfirm = { vm.delete(member); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun AddMemberButton(onClick: () -> Unit, modifier: Modifier = Modifier.padding(horizontal = 16.dp)) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.family_add_new))
    }
}

/** Compact member card: photo, name, relation and age. One card per row. */
@Composable
private fun MemberCard(
    member: FamilyMember,
    recordCount: Int,
    editMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MemberAvatar(member.photoFileName, member.relationType, size = 60.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(member.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            relationLabel(member),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Outlined.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(ageLabel(member.birthDate), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Number of medical records in this member's profile
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        pluralStringResource(R.plurals.records_count, recordCount, recordCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            if (editMode) {
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.action_move_up))
                }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_move_down))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                }
            } else {
                var menuOpen by remember { mutableStateOf(false) }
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
                            text = { Text(stringResource(R.string.member_edit_data)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.member_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}
