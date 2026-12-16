package com.hazem.familyhealth.ui.report

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.components.DateField
import com.hazem.familyhealth.ui.components.IconBadge
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.records.icon
import com.hazem.familyhealth.ui.records.tint
import com.hazem.familyhealth.ui.util.Intents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

private enum class Period { MONTH, SIX_MONTHS, YEAR, ALL, CUSTOM }

/**
 * Export a medical report as PDF: pick the period and the categories, with or without
 * attachment images; then preview it in the app, share it, save it to the phone or print it.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    memberId: Long?,
    tag: String?,
    onBack: () -> Unit,
    onPreview: (path: String, name: String) -> Unit,
) {
    val app = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val sourceFlow = remember(memberId, tag) {
        when {
            memberId != null -> app.recordsRepository.forMember(memberId)
            tag != null -> app.recordsRepository.withTag(tag)
            else -> app.recordsRepository.all()
        }
    }
    val rows by sourceFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val members by app.familyRepository.members.collectAsStateWithLifecycle(initialValue = emptyList())
    val member = members.firstOrNull { it.id == memberId }

    var period by rememberSaveable { mutableStateOf(Period.ALL) }
    var customFrom by rememberSaveable { mutableStateOf<LocalDate?>(LocalDate.now().minusMonths(3)) }
    var customTo by rememberSaveable { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var includeAttachments by rememberSaveable { mutableStateOf(true) }
    // Categories left out (so new categories are included by default)
    val excluded = remember { mutableStateListOf<Long>() }
    var generating by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<File?>(null) }

    val today = LocalDate.now()
    val (from, to) = when (period) {
        Period.MONTH -> today.minusMonths(1) to today
        Period.SIX_MONTHS -> today.minusMonths(6) to today
        Period.YEAR -> today.minusYears(1) to today
        Period.ALL -> null to null
        Period.CUSTOM -> customFrom to customTo
    }
    val request = ReportRequest(
        memberId = memberId,
        tag = tag,
        categoryIds = categories.map { it.id }.filter { it !in excluded }.toSet(),
        fromEpochDay = from?.toEpochDay(),
        toEpochDay = to?.toEpochDay(),
        includeAttachments = includeAttachments,
    )
    val selectedCount = rows.matching(request).size
    // Only offer categories that have records in the chosen source
    val countsByCategory = rows.groupingBy { it.categoryId }.eachCount()
    val usedCategories = categories.filter { (countsByCategory[it.id] ?: 0) > 0 }

    val savedText = stringResource(R.string.file_saved)
    val failedText = stringResource(R.string.report_failed)
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        val file = result
        if (target != null && file != null) scope.launch {
            val ok = runCatching { app.attachmentStorage.exportTo(file.absolutePath, target) }.isSuccess
            snackbar.showSnackbar(if (ok) savedText else failedText)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.report_screen_title))
                        Text(
                            member?.name ?: tag?.let { "#$it" }.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = {
                        generating = true
                        result = null
                        scope.launch {
                            val file = runCatching { MedicalReportBuilder(context).build(request) }.getOrNull()
                            generating = false
                            result = file
                            if (file == null) snackbar.showSnackbar(failedText)
                        }
                    },
                    enabled = !generating && selectedCount > 0,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    if (generating) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.report_generating))
                    } else {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.report_create), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---- Result ----
            result?.let { file ->
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Outlined.PictureAsPdf, MaterialTheme.colorScheme.error, size = 44.dp, iconSize = 24.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.report_ready), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${file.name} · ${formatSize(file.length())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { onPreview(file.absolutePath, file.name) }) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.report_preview))
                            }
                            FilledTonalButton(onClick = {
                                scope.launch {
                                    val uri = withContext(Dispatchers.IO) { app.attachmentStorage.shareUri(file, file.name) }
                                    Intents.share(context, file.name, null, listOf(uri), "application/pdf")
                                }
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_share))
                            }
                            OutlinedButton(onClick = { saveLauncher.launch(file.name) }) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_save_to_phone))
                            }
                            OutlinedButton(onClick = { printPdf(context, file) }) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.report_print))
                            }
                        }
                    }
                }
            }

            // ---- Period ----
            SectionLabel(stringResource(R.string.report_period))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Period.MONTH to R.string.period_month,
                    Period.SIX_MONTHS to R.string.period_six_months,
                    Period.YEAR to R.string.period_year,
                    Period.ALL to R.string.period_all,
                    Period.CUSTOM to R.string.period_custom,
                ).forEach { (p, label) ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p; result = null },
                        label = { Text(stringResource(label)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                    )
                }
            }
            if (period == Period.CUSTOM) {
                DateField(label = stringResource(R.string.period_from), date = customFrom, onDateChange = { customFrom = it; result = null })
                DateField(label = stringResource(R.string.period_to), date = customTo, onDateChange = { customTo = it; result = null })
            }

            // ---- Categories ----
            SectionLabel(stringResource(R.string.report_categories))
            if (usedCategories.isEmpty()) {
                Text(stringResource(R.string.report_no_records), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    usedCategories.forEach { c ->
                        val checked = c.id !in excluded
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { if (checked) excluded.add(c.id) else excluded.remove(c.id); result = null }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            IconBadge(c.icon, c.tint(), size = 32.dp, iconSize = 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(c.displayName(), modifier = Modifier.weight(1f))
                            Text("${countsByCategory[c.id] ?: 0}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (usedCategories.size > 1) {
                Row {
                    TextButton(onClick = { excluded.clear(); result = null }) { Text(stringResource(R.string.select_all)) }
                    TextButton(onClick = { excluded.clear(); excluded.addAll(usedCategories.map { it.id }); result = null }) { Text(stringResource(R.string.select_none)) }
                }
            }

            // ---- Attachments ----
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.report_include_attachments), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.report_include_attachments_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = includeAttachments, onCheckedChange = { includeAttachments = it; result = null })
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    pluralStringResource(R.plurals.report_will_include, selectedCount, selectedCount),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    else -> "${(bytes / 1024).coerceAtLeast(1)} KB"
}

/** Sends the PDF to the system print dialog (printers or "Save as PDF"). */
private fun printPdf(context: Context, file: File) {
    val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    manager.print(file.nameWithoutExtension, object : PrintDocumentAdapter() {
        override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancel?.isCanceled == true) { callback.onLayoutCancelled(); return }
            val info = PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor, cancel: CancellationSignal?, callback: WriteResultCallback) {
            runCatching {
                ParcelFileDescriptor.AutoCloseOutputStream(destination).use { out -> file.inputStream().use { it.copyTo(out) } }
            }.onSuccess { callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
                .onFailure { callback.onWriteFailed(it.message) }
        }
    }, null)
}
