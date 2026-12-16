package com.hazem.familyhealth.ui.screens.home

import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.family.firstName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
    @Suppress("UNUSED_PARAMETER") onOpenMember: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val app = appContainer()
    val recentFlow = remember { app.recordsRepository.recent(100) }
    val recent by recentFlow.collectAsStateWithLifecycle(initialValue = null)
    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val lookups = rememberLookups()
    val members by app.familyRepository.members.collectAsStateWithLifecycle<List<FamilyMember>?>(initialValue = null)
    var filter by rememberSaveable { mutableStateOf<Long?>(null) }
    // Tapping a member filters the list below; it never opens the profile (that lives in the family tab).
    var memberFilter by rememberSaveable { mutableStateOf<Long?>(null) }

    // The top of this screen (app bar, members, section title and category chips) stays put;
    // only the records list below scrolls, so the records get the rest of the height.
    Column(Modifier.fillMaxSize()) {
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

        SectionHeader(
            title = stringResource(R.string.home_family_section),
            actionLabel = stringResource(R.string.home_add_member),
            actionIcon = Icons.Outlined.PersonAddAlt,
            onAction = onAddMember,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 2.dp),
        )
        when {
            members == null -> Spacer(Modifier.height(96.dp))
            members.orEmpty().isEmpty() -> AppCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                EmptyState(
                    icon = Icons.Outlined.FamilyRestroom,
                    title = stringResource(R.string.home_no_members_title),
                    body = stringResource(R.string.home_no_members_body),
                    actionLabel = stringResource(R.string.home_add_member),
                    actionIcon = Icons.Outlined.PersonAddAlt,
                    onAction = onAddMember,
                )
            }
            else -> MembersCarousel(
                members = members.orEmpty(),
                selectedId = memberFilter,
                onToggle = { id -> memberFilter = if (memberFilter == id) null else id },
            )
        }

        SectionHeader(
            title = stringResource(R.string.home_recent_section),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
        )
        CategoryChips(categories = categories, selectedId = filter, onSelected = { filter = it })
        Spacer(Modifier.height(4.dp))

        val rows = recent?.filter {
            (memberFilter == null || it.memberId == memberFilter) && (filter == null || it.categoryId == filter)
        }
        when {
            rows == null -> Spacer(Modifier.weight(1f))
            rows.isEmpty() -> EmptyState(
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                title = stringResource(R.string.home_no_records_title),
                body = stringResource(R.string.home_no_records_body),
                modifier = Modifier.padding(top = 8.dp),
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(rows, key = { "r-${it.id}" }) { row ->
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
}

/**
 * Horizontal strip of family members: photo, first name and relation.
 * Tapping one filters the records below and marks it with a ring; tapping it again clears the filter.
 * The five circles are sized to share the row width, so five always fit whatever the screen width;
 * with more than five the strip scrolls sideways and the circles keep their size.
 */
@Composable
private fun MembersCarousel(
    members: List<FamilyMember>,
    selectedId: Long?,
    onToggle: (Long) -> Unit,
) {
    BoxWithConstraints {
        // 5 cells + 4 gaps + side padding must fit the width; never shrink below a readable size.
        val cell = ((maxWidth - 20.dp - 16.dp) / 5f).coerceIn(56.dp, 84.dp)
        val avatar = (cell - 18.dp).coerceIn(40.dp, 62.dp)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(members, key = { it.id }) { member ->
                val selected = member.id == selectedId
                Column(
                    modifier = Modifier
                        .width(cell)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onToggle(member.id) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .border(
                                width = if (selected) 3.dp else 2.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                shape = CircleShape,
                            )
                            .padding(3.dp),
                    ) {
                        MemberAvatar(member.photoFileName, member.relationType, size = avatar)
                    }
                    Text(
                        member.firstName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else null,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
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
        }
    }
}
