package com.hazem.familyhealth.ui.screens.directory

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Science
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.directory.ContactType
import com.hazem.familyhealth.data.directory.DirectoryEntry
import com.hazem.familyhealth.data.family.firstName
import com.hazem.familyhealth.ui.icons.AppIcons
import com.hazem.familyhealth.ui.records.Lookups
import com.hazem.familyhealth.ui.records.displayName
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import androidx.compose.material3.MaterialTheme

val ContactType.icon: ImageVector
    get() = when (this) {
        ContactType.DOCTOR -> Icons.Outlined.MedicalServices
        ContactType.PHARMACY -> Icons.Outlined.LocalPharmacy
        ContactType.LAB -> Icons.Outlined.Science
        ContactType.RADIOLOGY -> AppIcons.XRay
        ContactType.HOSPITAL -> Icons.Outlined.LocalHospital
        ContactType.OTHER -> Icons.Outlined.ContactPhone
    }

@Composable
fun ContactType.label(): String = stringResource(
    when (this) {
        ContactType.DOCTOR -> R.string.dir_type_doctor_one
        ContactType.PHARMACY -> R.string.dir_type_pharmacy_one
        ContactType.LAB -> R.string.dir_type_lab_one
        ContactType.RADIOLOGY -> R.string.dir_type_radiology_one
        ContactType.HOSPITAL -> R.string.dir_type_hospital_one
        ContactType.OTHER -> R.string.dir_type_other_one
    },
)

@Composable
fun ContactType.pluralLabel(): String = stringResource(
    when (this) {
        ContactType.DOCTOR -> R.string.dir_type_doctor
        ContactType.PHARMACY -> R.string.dir_type_pharmacy
        ContactType.LAB -> R.string.dir_type_lab
        ContactType.RADIOLOGY -> R.string.dir_type_radiology
        ContactType.HOSPITAL -> R.string.dir_type_hospital
        ContactType.OTHER -> R.string.dir_type_other
    },
)

@Composable
fun ContactType.tint(): Color {
    val c = FamilyHealthTheme.extended
    return when (this) {
        ContactType.DOCTOR -> c.catVisit
        ContactType.PHARMACY -> c.catPharmacy
        ContactType.LAB -> c.catLabs
        ContactType.RADIOLOGY -> c.catRadiology
        ContactType.HOSPITAL -> c.catSurgery
        ContactType.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/** Name to show; a number typed without a name falls back to the category of its record. */
@Composable
fun DirectoryEntry.displayName(lookups: Lookups): String =
    name.ifBlank { lastSource?.first?.let { lookups.categories[it]?.displayName() } ?: type.label() }

/** "(from Omar's ENT visit)" style line. */
@Composable
fun DirectoryEntry.sourceLine(lookups: Lookups): String? {
    val (catId, memberId) = lastSource ?: return null
    val category = lookups.categories[catId]?.displayName() ?: return null
    val member = lookups.members[memberId]?.firstName ?: return null
    return stringResource(R.string.directory_from, category, member)
}

/** Text used when sharing a contact. */
@Composable
fun DirectoryEntry.shareText(lookups: Lookups): String = buildString {
    appendLine(displayName(lookups))
    appendLine(listOfNotNull(type.label(), specialty).joinToString(" · "))
    phones.forEach { appendLine("${stringResource(R.string.action_call)}: $it") }
    whatsapps.forEach { appendLine("${stringResource(R.string.action_whatsapp)}: $it") }
    notes?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
    append(stringResource(R.string.shared_from_app))
}
