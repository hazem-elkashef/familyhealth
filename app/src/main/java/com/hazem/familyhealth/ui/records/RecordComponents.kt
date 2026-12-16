package com.hazem.familyhealth.ui.records

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.firstName
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.files.PdfPages
import com.hazem.familyhealth.data.files.decodeSampled
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.family.MemberAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Categories, members and fields, kept up to date from the database. */
@Composable
fun rememberLookups(): Lookups {
    val app = appContainer()
    val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val members by app.familyRepository.members.collectAsStateWithLifecycle(initialValue = emptyList())
    val fields by app.recordsRepository.allFields.collectAsStateWithLifecycle(initialValue = emptyList())
    return remember(categories, members, fields) {
        Lookups(
            categories = categories.associateBy { it.id },
            members = members.associateBy { it.id },
            fields = fields.groupBy { it.categoryId },
        )
    }
}

@Composable
fun formatDate(epochDay: Long, pattern: String = "d MMM yyyy"): String {
    val locale = LocalConfiguration.current.locales[0]
    return LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** A record in any list: category badge with the member's photo, title, date, attachments, tags. */
@Composable
fun RecordCard(
    row: RecordRow,
    lookups: Lookups,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMember: Boolean = true,
) {
    val category = lookups.categories[row.categoryId]
    val member = lookups.members[row.memberId]
    val tint = category?.tint() ?: MaterialTheme.colorScheme.primary
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(tint.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(category?.icon ?: CategoryIcons.of(""), contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                }
                if (showMember && member != null) {
                    MemberAvatar(
                        member.photoFileName,
                        member.relationType,
                        size = 24.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 6.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                // Line 1 (large): category · member — e.g. "Medical visit · Wessam"
                val headline = listOfNotNull(
                    category?.displayName(),
                    if (showMember) member?.firstName else null,
                ).joinToString(" · ")
                Text(
                    headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // Line 2 (muted): visit type · doctor — e.g. "Internal medicine · Dr. Mohamed Gamal"
                val details = recordDetails(row.fieldValues, category, lookups.fields[row.categoryId])
                if (details.isNotBlank()) {
                    Text(
                        details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (row.tags.isNotEmpty()) {
                    Text(
                        row.tags.joinToString("  ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(formatDate(row.dateEpochDay), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (row.attachmentCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = stringResource(R.string.has_attachments), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(row.attachmentCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** [All] + one chip per category (built-in and custom). `selectedId == null` means All. */
@Composable
fun CategoryChips(
    categories: List<Category>,
    selectedId: Long?,
    onSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<Long, Int>? = null,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelected(null) },
                label = { Text(stringResource(R.string.filter_all)) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
        items(categories, key = { it.id }) { category ->
            val tint = category.tint()
            val selected = selectedId == category.id
            val count = counts?.get(category.id)
            FilterChip(
                selected = selected,
                onClick = { onSelected(category.id) },
                label = { Text(if (count != null) "${category.displayName()} ($count)" else category.displayName()) },
                leadingIcon = {
                    Icon(category.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selected) MaterialTheme.colorScheme.onPrimary else tint)
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = tint,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** [All] + one chip per family member. */
@Composable
fun MemberChips(
    members: List<FamilyMember>,
    selectedId: Long?,
    onSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelected(null) },
                label = { Text(stringResource(R.string.filter_all_members)) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
        items(members, key = { it.id }) { member ->
            FilterChip(
                selected = selectedId == member.id,
                onClick = { onSelected(member.id) },
                label = { Text(member.firstName) },
                leadingIcon = { MemberAvatar(member.photoFileName, member.relationType, size = 22.dp) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

private object ThumbCache : LruCache<String, ImageBitmap>(60)

/** Loads a preview of an attachment: the image itself, or the first page of a PDF. */
@Composable
fun rememberAttachmentPreview(fileName: String, mimeType: String, size: Dp): ImageBitmap? {
    val app = appContainer()
    val px = with(LocalDensity.current) { size.roundToPx() }
    val key = "$fileName@$px"
    val bitmap by produceState(initialValue = ThumbCache.get(key), key) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            val file: File = app.attachmentStorage.file(fileName)
            if (!file.exists()) return@withContext null
            runCatching {
                when {
                    mimeType.startsWith("image/") -> decodeSampled(file, px)
                    mimeType == "application/pdf" -> PdfPages.render(file, 0, px)
                    else -> null
                }
            }.getOrNull()?.asImageBitmap()
        }?.also { ThumbCache.put(key, it) }
    }
    return bitmap
}

/** Square thumbnail used in forms and record details. */
@Composable
fun AttachmentThumb(
    fileName: String,
    mimeType: String,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val preview = rememberAttachmentPreview(fileName, mimeType, size)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (preview != null) {
                Image(preview, contentDescription = displayName, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(RoundedCornerShape(14.dp)))
            } else {
                Icon(
                    if (mimeType == "application/pdf") Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                    contentDescription = displayName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.4f),
                )
            }
            if (mimeType == "application/pdf") {
                Surface(
                    color = MaterialTheme.colorScheme.error,
                    shape = RoundedCornerShape(topStart = 8.dp),
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) {
                    Text("PDF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onError, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                }
            }
        }
    }
}
