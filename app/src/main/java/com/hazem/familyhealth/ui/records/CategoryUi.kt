package com.hazem.familyhealth.ui.records

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessible
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.ui.icons.AppIcons
import com.hazem.familyhealth.ui.model.BaseCategory
import com.hazem.familyhealth.ui.model.color
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import androidx.compose.material3.MaterialTheme
import java.time.LocalDate

/** Icons a category can use. Keys are stored in the database. */
object CategoryIcons {
    val all: List<Pair<String, ImageVector>> = listOf(
        "visit" to Icons.Outlined.MedicalServices,
        "pharmacy" to Icons.Outlined.Medication,
        "labs" to Icons.Outlined.Science,
        "radiology" to AppIcons.XRay,
        "surgery" to Icons.Outlined.Healing,
        "hospital" to Icons.Outlined.LocalHospital,
        "heart" to Icons.Outlined.MonitorHeart,
        "eye" to Icons.Outlined.Visibility,
        "ear" to Icons.Outlined.Hearing,
        "mind" to Icons.Outlined.Psychology,
        "vaccine" to Icons.Outlined.Vaccines,
        "child" to Icons.Outlined.ChildCare,
        "physio" to Icons.Outlined.Accessible,
        "fitness" to Icons.Outlined.FitnessCenter,
        "blood" to Icons.Outlined.Bloodtype,
        "wellness" to Icons.Outlined.SelfImprovement,
        "spa" to Icons.Outlined.Spa,
        "info" to Icons.Outlined.MedicalInformation,
        "love" to Icons.Outlined.Favorite,
    )
    private val byKey = all.toMap()
    fun of(key: String): ImageVector = byKey[key] ?: Icons.Outlined.MedicalInformation
}

/** Colours offered for custom categories (stored as ARGB). */
val CategoryPalette: List<Long> = listOf(
    0xFF0E7490, 0xFF5E8C7A, 0xFF7B6FC4, 0xFF3B6FB6, 0xFFD9705A,
    0xFFC98A1B, 0xFFC2577F, 0xFF4F5BD5, 0xFF2E8B57, 0xFF64748B,
)

fun BaseCategory.Companion.fromKey(key: String?): BaseCategory? = BaseCategory.entries.firstOrNull { it.key == key }

@Composable
fun Category.displayName(): String {
    val base = BaseCategory.fromKey(builtInKey)
    return if (base != null) stringResource(base.titleRes) else name.orEmpty()
}

val Category.icon: ImageVector get() = CategoryIcons.of(iconKey)

@Composable
fun Category.tint(): Color {
    BaseCategory.fromKey(builtInKey)?.let { return it.color }
    val c = Color(color ?: 0xFF0E7490)
    // Lighter version on dark backgrounds so it stays readable
    val dark = MaterialTheme.colorScheme.background.luminanceApprox() < 0.3f
    return if (dark) lerp(c, Color.White, 0.35f) else c
}

private fun Color.luminanceApprox() = 0.299f * red + 0.587f * green + 0.114f * blue

@Composable
fun categoryColorPreview(argb: Long): Color {
    val c = Color(argb)
    val dark = MaterialTheme.colorScheme.background.luminanceApprox() < 0.3f
    return if (dark) lerp(c, Color.White, 0.35f) else c
}

/** Label of a field: custom label, or the built-in name for its key. */
@Composable
fun CategoryField.displayLabel(): String {
    label?.takeIf { it.isNotBlank() }?.let { return it }
    val res = FieldLabels[key]
    return if (res != null) stringResource(res) else key
}

/** String resource of a built-in field's label (null for custom fields). */
fun fieldLabelRes(key: String): Int? = FieldLabels[key]

private val FieldLabels: Map<String, Int> = mapOf(
    FieldKeys.VISIT_TYPE to R.string.field_visit_type,
    FieldKeys.DOCTOR_NAME to R.string.field_doctor_name,
    FieldKeys.DIAGNOSIS to R.string.field_diagnosis,
    FieldKeys.VISIT_REASON to R.string.field_visit_reason,
    FieldKeys.DOCTOR_PHONE to R.string.field_doctor_phone,
    FieldKeys.SPECIALTY to R.string.field_specialty,
    FieldKeys.NOTES to R.string.field_notes,
    FieldKeys.RX_SOURCE to R.string.field_rx_source,
    FieldKeys.PHARMACY_NAME to R.string.field_pharmacy_name,
    FieldKeys.PHARMACY_PHONE to R.string.field_pharmacy_phone,
    FieldKeys.PHARMACY_WHATSAPP to R.string.field_pharmacy_whatsapp,
    FieldKeys.LAB_NAME to R.string.field_lab_name,
    FieldKeys.LAB_PHONE to R.string.field_lab_phone,
    FieldKeys.SCAN_TYPE to R.string.field_scan_type,
    FieldKeys.CENTER_NAME to R.string.field_center_name,
    FieldKeys.CENTER_PHONE to R.string.field_center_phone,
    FieldKeys.SURGERY_TYPE to R.string.field_surgery_type,
    FieldKeys.HOSPITAL to R.string.field_hospital,
    FieldKeys.HOSPITAL_PHONE to R.string.field_hospital_phone,
    FieldKeys.TITLE to R.string.field_title,
    FieldKeys.PHONE to R.string.field_phone,
    FieldKeys.ATTACHMENTS to R.string.field_attachments,
    "prescription" to R.string.field_prescription_files,
    "prescription_image" to R.string.field_prescription_image,
    "invoice_image" to R.string.field_invoice_image,
    "lab_request" to R.string.field_lab_request,
    "lab_result" to R.string.field_lab_result,
    "scan_images" to R.string.field_scan_images,
    "scan_report" to R.string.field_scan_report,
    "hospital_report" to R.string.field_hospital_report,
)

@Composable
fun choiceLabel(option: String): String = when (option) {
    FieldKeys.RX_FROM_VISIT -> stringResource(R.string.rx_from_visit)
    FieldKeys.RX_OTC -> stringResource(R.string.rx_otc)
    else -> option
}

@Composable
fun fieldTypeLabel(type: FieldType): String = stringResource(
    when (type) {
        FieldType.TEXT -> R.string.ftype_text
        FieldType.MULTILINE -> R.string.ftype_multiline
        FieldType.NUMBER -> R.string.ftype_number
        FieldType.PHONE -> R.string.ftype_phone
        FieldType.WHATSAPP -> R.string.ftype_whatsapp
        FieldType.DATE -> R.string.ftype_date
        FieldType.CHOICE -> R.string.ftype_choice
        FieldType.ATTACHMENTS -> R.string.ftype_attachments
    },
)

/** Everything a record list needs to draw its cards. */
@Immutable
data class Lookups(
    val categories: Map<Long, Category> = emptyMap(),
    val members: Map<Long, FamilyMember> = emptyMap(),
    val fields: Map<Long, List<CategoryField>> = emptyMap(),
)

/** One-line title for a record, e.g. "ENT visit · Dr. Ahmed Khalil". */
@Composable
fun recordTitle(values: Map<String, String>, category: Category?, fields: List<CategoryField>?): String {
    val keys = DefaultCategories.titleKeys[category?.builtInKey]
        ?: fields.orEmpty().filter { !it.isHidden && (it.type == FieldType.TEXT) }.map { it.key }.take(2)
    val parts = keys.mapNotNull { values[it]?.trim()?.takeIf(String::isNotEmpty) }.distinct().take(2)
    val name = category?.displayName().orEmpty()
    val rx = values[FieldKeys.RX_SOURCE]?.let { choiceLabel(it) }
    return when {
        category?.builtInKey == DefaultCategories.PHARMACY ->
            listOfNotNull(parts.firstOrNull() ?: name, rx).joinToString(" · ")
        parts.isEmpty() -> name
        else -> parts.joinToString(" · ")
    }
}

/** Second line of a record card: the record's own details only (no category fallback). */
@Composable
fun recordDetails(values: Map<String, String>, category: Category?, fields: List<CategoryField>?): String {
    val keys = DefaultCategories.titleKeys[category?.builtInKey]
        ?: fields.orEmpty().filter { !it.isHidden && it.type == FieldType.TEXT }.map { it.key }.take(2)
    val parts = keys.mapNotNull { values[it]?.trim()?.takeIf(String::isNotEmpty) }.distinct().take(2).toMutableList()
    if (category?.builtInKey == DefaultCategories.PHARMACY) {
        values[FieldKeys.RX_SOURCE]?.let { parts += choiceLabel(it) }
    }
    return parts.joinToString(" · ")
}

fun LocalDate.isTodayOrBefore(): Boolean = !isAfter(LocalDate.now())
