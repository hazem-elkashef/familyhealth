package com.hazem.familyhealth.ui.screens.home

import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.family.firstName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.backup.BackupCloudIcon
import com.hazem.familyhealth.ui.backup.rememberBackupAction
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.relationLabel
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.AppLogo
import com.hazem.familyhealth.ui.records.CategoryChips
import com.hazem.familyhealth.ui.records.RecordCard
import com.hazem.familyhealth.ui.records.rememberLookups
import androidx.compose.runtime.remember
import com.hazem.familyhealth.ui.components.EmptyState
import com.hazem.familyhealth.ui.components.SectionHeader
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    onAddMember: () -> Unit,
    onOpenMember: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val app = appContainer()
    val recentFlow = remember { app.recordsRepository.recent(100) }
    val recent by recentFlow.collectAsStateWithLifecycle(initialValue = null)
    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val lookups = rememberLookups()
    val members by app.familyRepository.members.collectAsStateWithLifecycle<List<FamilyMember>?>(initialValue = null)
    var filter by rememberSaveable { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    // Backup status cloud: tap = back up now (or pick the backup folder the first time)
                    val backup by app.backupSettings.status.collectAsStateWithLifecycle()
                    val backupAction = rememberBackupAction(onNeedsPassword = onOpenBackup)
                    IconButton(onClick = backupAction) { BackupCloudIcon(backup.state) }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.action_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }

        // Family members
        item {
            SectionHeader(
                title = stringResource(R.string.home_family_section),
                actionLabel = stringResource(R.string.home_add_member),
                actionIcon = Icons.Outlined.PersonAddAlt,
                onAction = onAddMember,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp),
            )
        }
        item {
            val list = members
            when {
                list == null -> Spacer(Modifier.height(96.dp))
                list.isEmpty() -> AppCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    EmptyState(
                        icon = Icons.Outlined.FamilyRestroom,
                        title = stringResource(R.string.home_no_members_title),
                        body = stringResource(R.string.home_no_members_body),
                        actionLabel = stringResource(R.string.home_add_member),
                        actionIcon = Icons.Outlined.PersonAddAlt,
                        onAction = onAddMember,
                    )
                }
                else -> MembersCarousel(list, onOpenMember, onAddMember)
            }
        }

        // Category filter + recent records
        item {
            SectionHeader(
                title = stringResource(R.string.home_recent_section),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 8.dp),
            )
        }
        item {
            CategoryChips(categories = categories, selectedId = filter, onSelected = { filter = it })
        }
        val rows = recent?.filter { filter == null || it.categoryId == filter }
        when {
            rows == null -> Unit
            rows.isEmpty() -> item {
                EmptyState(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = stringResource(R.string.home_no_records_title),
                    body = stringResource(R.string.home_no_records_body),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            else -> items(rows, key = { "r-${it.id}" }) { row ->
                RecordCard(
                    row = row,
                    lookups = lookups,
                    onClick = { onOpenRecord(row.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/** Horizontal strip of family members: photo, first name and relation. */
@Composable
private fun MembersCarousel(
    members: List<FamilyMember>,
    onOpenMember: (Long) -> Unit,
    onAddMember: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(members, key = { it.id }) { member ->
            Column(
                modifier = Modifier
                    .width(84.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onOpenMember(member.id) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                        .padding(3.dp),
                ) {
                    MemberAvatar(member.photoFileName, member.relationType, size = 62.dp)
                }
                Text(
                    member.firstName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    relationLabel(member),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "add") {
            Column(
                modifier = Modifier
                    .width(84.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onAddMember)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(68.dp)
                        .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
                Text(
                    stringResource(R.string.action_add),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
