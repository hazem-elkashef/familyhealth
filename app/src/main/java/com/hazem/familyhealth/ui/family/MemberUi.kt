package com.hazem.familyhealth.ui.family

import com.hazem.familyhealth.data.family.relationType
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Boy
import androidx.compose.material.icons.outlined.Elderly
import androidx.compose.material.icons.outlined.ElderlyWoman
import androidx.compose.material.icons.outlined.Girl
import androidx.compose.material.icons.outlined.Man
import androidx.compose.material.icons.outlined.Woman
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.FamilyHealthApp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.Relation
import com.hazem.familyhealth.data.files.decodeSampled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Period

/** Relation label; for "Other" shows the user's own wording when given. */
@Composable
fun relationLabel(member: FamilyMember): String {
    val custom = member.customRelation?.trim()
    return if (member.relationType == Relation.OTHER && !custom.isNullOrEmpty()) custom
    else stringResource(member.relationType.labelRes)
}

/** "38 years", "7 months", "12 days" — always computed from the birth date. */
@Composable
fun ageLabel(birthDate: LocalDate, today: LocalDate = LocalDate.now()): String {
    if (birthDate.isAfter(today)) return stringResource(R.string.age_newborn)
    val p = Period.between(birthDate, today)
    return when {
        p.years >= 1 -> pluralStringResource(R.plurals.age_years, p.years, p.years)
        p.months >= 1 -> pluralStringResource(R.plurals.age_months, p.months, p.months)
        p.days >= 1 -> pluralStringResource(R.plurals.age_days, p.days, p.days)
        else -> stringResource(R.string.age_newborn)
    }
}

fun Relation.defaultIcon(): ImageVector = when {
    isElder && isFemale -> Icons.Outlined.ElderlyWoman
    isElder -> Icons.Outlined.Elderly
    isChild && isFemale -> Icons.Outlined.Girl
    isChild -> Icons.Outlined.Boy
    isFemale -> Icons.Outlined.Woman
    else -> Icons.Outlined.Man
}

private object PhotoCache : LruCache<String, ImageBitmap>(40)

/** Loads a stored profile photo off the main thread, with a small memory cache. */
@Composable
fun rememberProfilePhoto(fileName: String?, size: Dp): ImageBitmap? {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val key = fileName?.let { "$it@$px" }
    val bitmap by produceState(initialValue = key?.let { PhotoCache.get(it) }, key) {
        if (key == null) { value = null; return@produceState }
        PhotoCache.get(key)?.let { value = it; return@produceState }
        val storage = (context.applicationContext as FamilyHealthApp).photoStorage
        value = withContext(Dispatchers.IO) {
            storage.file(fileName)?.let { decodeSampled(it, px) }?.asImageBitmap()
        }?.also { PhotoCache.put(key, it) }
    }
    return bitmap
}

/** Round profile picture, or a relation-based icon when there is no photo. */
@Composable
fun MemberAvatar(
    photoFileName: String?,
    relation: Relation,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val photo = rememberProfilePhoto(photoFileName, size)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        } else {
            Icon(
                imageVector = relation.defaultIcon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.58f),
            )
        }
    }
}
