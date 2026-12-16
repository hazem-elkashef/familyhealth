package com.hazem.familyhealth.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.relationLabel
import com.hazem.familyhealth.ui.model.BaseCategory
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.fromKey
import com.hazem.familyhealth.ui.records.icon
import com.hazem.familyhealth.ui.records.tint

/**
 * Sheet opened by every + button.
 * Step 1: choose a family member (skipped when one is already known or there is only one).
 * Step 2: choose a category (skipped when opened from a category's page) → the form opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecordSheet(
    members: List<FamilyMember>,
    categories: List<Category>,
    preselectedMemberId: Long,
    preselectedCategoryId: Long,
    onDismiss: () -> Unit,
    onAddMember: () -> Unit,
    onChosen: (memberId: Long, categoryId: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chosenId by rememberSaveable { mutableLongStateOf(preselectedMemberId) }
    val effective = members.firstOrNull { it.id == chosenId } ?: members.singleOrNull()
    val canGoBack = preselectedMemberId == 0L && members.size > 1

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            when {
                members.isEmpty() -> {
                    SheetTitle(stringResource(R.string.sheet_choose_member))
                    EmptyState(
                        icon = Icons.Outlined.FamilyRestroom,
                        title = stringResource(R.string.home_no_members_title),
                        body = stringResource(R.string.sheet_no_members),
                        actionLabel = stringResource(R.string.home_add_member),
                        actionIcon = Icons.Outlined.PersonAddAlt,
                        onAction = onAddMember,
                    )
                }
                effective == null -> {
                    SheetTitle(stringResource(R.string.sheet_choose_member))
                    LazyColumn(Modifier.heightIn(max = 460.dp)) {
                        items(members, key = { it.id }) { member ->
                            ListItem(
                                headlineContent = { Text(member.name, style = MaterialTheme.typography.titleMedium) },
                                supportingContent = { Text(relationLabel(member)) },
                                leadingContent = { MemberAvatar(member.photoFileName, member.relationType, size = 44.dp) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier
                                    .clickable {
                                        if (preselectedCategoryId != 0L) onChosen(member.id, preselectedCategoryId) else chosenId = member.id
                                    }
                                    .padding(horizontal = 8.dp),
                            )
                        }
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, end = 24.dp)) {
                        if (canGoBack) {
                            IconButton(onClick = { chosenId = 0L }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        }
                        Column(Modifier.padding(start = if (canGoBack) 0.dp else 16.dp)) {
                            Text(stringResource(R.string.sheet_choose_category), style = MaterialTheme.typography.titleLarge)
                            Text(
                                stringResource(R.string.sheet_for_member, effective.name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LazyColumn(Modifier.heightIn(max = 520.dp)) {
                        items(categories, key = { it.id }) { category ->
                            val base = BaseCategory.fromKey(category.builtInKey)
                            ListItem(
                                headlineContent = { Text(category.displayName(), style = MaterialTheme.typography.titleMedium) },
                                supportingContent = if (base != null) { { Text(stringResource(base.descriptionRes)) } } else null,
                                leadingContent = { IconBadge(category.icon, category.tint(), size = 44.dp, iconSize = 24.dp) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier
                                    .clickable { onChosen(effective.id, category.id) }
                                    .padding(horizontal = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
}
