package com.hazem.familyhealth.ui.screens.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.EmptyState
import com.hazem.familyhealth.ui.records.MemberChips
import com.hazem.familyhealth.ui.records.RecordCard
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.rememberLookups
import com.hazem.familyhealth.ui.records.tint

/** All records of one category, for every member, with a member filter on top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryRecordsScreen(
    categoryId: Long,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onEditFields: () -> Unit,
    onAddRecord: (memberId: Long?) -> Unit,
) {
    val app = appContainer()
    val flow = remember(categoryId) { app.recordsRepository.forCategory(categoryId) }
    val rows by flow.collectAsStateWithLifecycle(initialValue = null)
    val lookups = rememberLookups()
    val category = lookups.categories[categoryId]
    var memberFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    val members = lookups.members.values.sortedBy { it.sortOrder }
    val shown = rows.orEmpty().filter { memberFilter == null || it.memberId == memberFilter }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(category?.displayName().orEmpty())
                        Text(
                            pluralStringResource(R.plurals.records_count, shown.size, shown.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = category?.tint() ?: MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    IconButton(onClick = onEditFields) { Icon(Icons.Outlined.Tune, contentDescription = stringResource(R.string.category_fields)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddRecord(memberFilter) },
                containerColor = category?.tint() ?: MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(50),
            ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_record), modifier = Modifier.size(30.dp)) }
        },
    ) { padding ->
        RecordList(
            rows = rows?.let { shown },
            lookups = lookups,
            onOpenRecord = onOpenRecord,
            modifier = Modifier.padding(padding),
            header = {
                if (members.size > 1) {
                    MemberChips(members = members, selectedId = memberFilter, onSelected = { memberFilter = it })
                }
            },
            showMember = true,
        )
    }
}

/** Every record carrying one tag (one illness or episode across categories). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagRecordsScreen(tag: String, onBack: () -> Unit, onOpenRecord: (Long) -> Unit, onExport: () -> Unit) {
    val app = appContainer()
    val flow = remember(tag) { app.recordsRepository.withTag(tag) }
    val rows by flow.collectAsStateWithLifecycle(initialValue = null)
    val lookups = rememberLookups()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("#$tag")
                        Text(stringResource(R.string.tag_screen_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    IconButton(onClick = onExport) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = stringResource(R.string.report_tag_export))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        RecordList(rows = rows, lookups = lookups, onOpenRecord = onOpenRecord, modifier = Modifier.padding(padding), header = {}, showMember = true)
    }
}

@Composable
private fun RecordList(
    rows: List<RecordRow>?,
    lookups: com.hazem.familyhealth.ui.records.Lookups,
    onOpenRecord: (Long) -> Unit,
    modifier: Modifier,
    header: @Composable () -> Unit,
    showMember: Boolean,
) {
    // The header (member filter chips) stays fixed; only the records scroll.
    Column(modifier = modifier) {
    header()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            rows == null -> item { Spacer(Modifier.height(1.dp)) }
            rows.isEmpty() -> item {
                EmptyState(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = stringResource(R.string.home_no_records_title),
                    body = stringResource(R.string.list_no_records_body),
                )
            }
            else -> items(rows, key = { it.id }) { row ->
                RecordCard(
                    row = row,
                    lookups = lookups,
                    onClick = { onOpenRecord(row.id) },
                    showMember = showMember,
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                )
            }
        }
    }
    }
}
