package com.hazem.familyhealth.ui.report

import android.content.Context
import android.graphics.Typeface
import android.text.Layout
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.hazem.familyhealth.FamilyHealthApp
import com.hazem.familyhealth.R
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.Relation
import com.hazem.familyhealth.data.family.birthDate
import com.hazem.familyhealth.data.family.bloodTypeValue
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.files.PdfPages
import com.hazem.familyhealth.data.files.decodeSampled
import com.hazem.familyhealth.data.records.Category
import com.hazem.familyhealth.data.records.CategoryField
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys
import com.hazem.familyhealth.data.records.FieldType
import com.hazem.familyhealth.data.records.RecordRow
import com.hazem.familyhealth.data.records.isImage
import com.hazem.familyhealth.data.records.isPdf
import com.hazem.familyhealth.ui.records.fieldLabelRes
import com.hazem.familyhealth.ui.theme.CatLabsLight
import com.hazem.familyhealth.ui.theme.CatPharmacyLight
import com.hazem.familyhealth.ui.theme.CatRadiologyLight
import com.hazem.familyhealth.ui.theme.CatSurgeryLight
import com.hazem.familyhealth.ui.theme.CatVisitLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.format.DateTimeFormatter

/** What goes into a report. Either a member's records, or every record with a tag. */
data class ReportRequest(
    val memberId: Long?,
    val tag: String?,
    val categoryIds: Set<Long>,
    val fromEpochDay: Long?,
    val toEpochDay: Long?,
    val includeAttachments: Boolean,
)

/** Records selected by a request (shared by the screen's counter and the PDF). */
fun List<RecordRow>.matching(r: ReportRequest): List<RecordRow> = filter { row ->
    row.categoryId in r.categoryIds &&
        (r.fromEpochDay == null || row.dateEpochDay >= r.fromEpochDay) &&
        (r.toEpochDay == null || row.dateEpochDay <= r.toEpochDay)
}

/**
 * Builds the medical report PDF. Uses the Activity context so texts follow the app language.
 * Visits, labs… are grouped by category for a member report, and shown in date order for a
 * tag report (the story of one illness).
 */
class MedicalReportBuilder(private val context: Context) {

    private val app = context.applicationContext as FamilyHealthApp
    private val res = context.resources
    private val locale = res.configuration.locales[0]
    private val rtl = res.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL

    private val ink = 0xFF1E293B.toInt()
    private val muted = 0xFF475569.toInt()
    private val primary = 0xFF0E7490.toInt()

    suspend fun build(request: ReportRequest): File = withContext(Dispatchers.IO) {
        val records = app.recordsRepository
        val categories = records.categories.first().associateBy { it.id }
        val order = records.categories.first().map { it.id }
        val members = app.familyRepository.members.first().associateBy { it.id }
        val fields = records.allFields.first().groupBy { it.categoryId }

        val source = when {
            request.memberId != null -> records.forMember(request.memberId).first()
            request.tag != null -> records.withTag(request.tag).first()
            else -> records.all().first()
        }
        val rows = source.matching(request).sortedByDescending { it.dateEpochDay }
        val member = request.memberId?.let { members[it] }

        val regular = ResourcesCompat.getFont(context, R.font.tajawal_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy  HH:mm", locale))
        val w = PdfWriter(rtl, regular, bold) { page -> res.getString(R.string.report_footer, generatedAt, page) }

        try {
            val title = w.paint(20f, primary, isBold = true)
            val h2 = w.paint(12.5f, ink, isBold = true)
            val body = w.paint(10.5f, ink)
            val small = w.paint(9f, muted)

            // ---------- Cover / header ----------
            w.newPage()
            w.text(res.getString(R.string.app_name), w.paint(10f, muted, isBold = true), after = 2f)
            w.text(
                if (member != null) res.getString(R.string.report_title_member, member.name)
                else res.getString(R.string.report_title_tag, request.tag.orEmpty()),
                title, after = 6f,
            )
            w.text(periodText(request), small, after = 2f)
            w.text(res.getQuantityString(R.plurals.records_count, rows.size, rows.size), small, after = 10f)

            if (member != null) memberCard(w, member, body, h2, app.familyRepository.profileFields.first())
            if (member == null) {
                // Tag report: who is involved
                val names = rows.map { it.memberId }.distinct().mapNotNull { members[it]?.name }
                if (names.isNotEmpty()) w.field(res.getString(R.string.report_members), names.joinToString("، "), body, primary)
            }
            w.divider()

            if (rows.isEmpty()) {
                w.text(res.getString(R.string.report_empty), body)
            } else if (member != null) {
                // Grouped by category, in the user's category order
                rows.groupBy { it.categoryId }.toSortedMap(compareBy { order.indexOf(it) }).forEach { (catId, group) ->
                    val cat = categories[catId]
                    w.band("${categoryName(cat)}  (${group.size})", colorOf(cat))
                    group.forEach { recordBlock(w, it, cat, fields[catId].orEmpty(), null, request.includeAttachments, body, h2, small) }
                }
            } else {
                rows.sortedBy { it.dateEpochDay }.forEach { row ->
                    val cat = categories[row.categoryId]
                    recordBlock(w, row, cat, fields[row.categoryId].orEmpty(), members[row.memberId], request.includeAttachments, body, h2, small)
                }
            }

            w.space(10f)
            w.text(res.getString(R.string.report_disclaimer), small, align = Layout.Alignment.ALIGN_CENTER)

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() } // keep only the latest report
            val who = (member?.name ?: request.tag ?: "report").replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            val file = File(dir, "FamilyHealth_${who}_${LocalDate.now()}.pdf")
            w.writeTo(file)
            file
        } catch (t: Throwable) {
            w.close()
            throw t
        }
    }

    private fun memberCard(w: PdfWriter, m: FamilyMember, body: android.text.TextPaint, h2: android.text.TextPaint, extra: List<com.hazem.familyhealth.data.family.ProfileField>) {
        w.text(m.name, h2, after = 4f)
        val relation = if (m.relationType == Relation.OTHER && !m.customRelation.isNullOrBlank()) m.customRelation else res.getString(m.relationType.labelRes)
        w.field(res.getString(R.string.member_relation), relation, body, primary)
        w.field(res.getString(R.string.member_birth_date), "${date(m.birthDateEpochDay, "d MMMM yyyy")}  (${age(m.birthDate)})", body, primary)
        w.field(res.getString(R.string.member_blood_type), m.bloodTypeValue.label ?: res.getString(R.string.blood_unknown), body, primary)
        w.field(res.getString(R.string.member_allergies), m.allergies.joinToString("، ").ifEmpty { res.getString(R.string.none_recorded) }, body, 0xFFDC2626.toInt())
        w.field(res.getString(R.string.member_chronic), m.chronicConditions.joinToString("، ").ifEmpty { res.getString(R.string.none_recorded) }, body, 0xFFD97706.toInt())
        extra.forEach { f ->
            val raw = m.extraValues[f.key]?.trim().orEmpty()
            if (raw.isEmpty()) return@forEach
            val v = if (f.type == com.hazem.familyhealth.data.family.ProfileFieldType.DATE) raw.toLongOrNull()?.let { date(it, "d MMMM yyyy") } ?: raw else raw
            w.field(f.label, v, body, primary)
        }
    }

    private suspend fun recordBlock(
        w: PdfWriter,
        row: RecordRow,
        cat: Category?,
        fields: List<CategoryField>,
        member: FamilyMember?,
        withAttachments: Boolean,
        body: android.text.TextPaint,
        h2: android.text.TextPaint,
        small: android.text.TextPaint,
    ) {
        val visible = fields.filter { !it.isHidden }
        val heading = buildString {
            append(date(row.dateEpochDay, "d MMMM yyyy"))
            append("  —  ")
            if (member != null) append(categoryName(cat)).append(" · ").append(member.name).append(" · ")
            append(title(row, cat, visible))
        }
        w.ensure(60f)
        w.accent(colorOf(cat), 16f)
        w.text(heading, h2, inset = 8f, after = 4f)

        visible.filter { it.type != FieldType.ATTACHMENTS }.forEach { f ->
            val raw = row.fieldValues[f.key]?.trim().orEmpty()
            if (raw.isEmpty()) return@forEach
            val value = when (f.type) {
                FieldType.CHOICE -> choice(raw)
                FieldType.DATE -> raw.toLongOrNull()?.let { date(it, "d MMMM yyyy") } ?: raw
                else -> raw.replace("\n", "، ")
            }
            w.field(label(f), value, body, colorOf(cat), inset = 8f)
        }
        if (row.linkedRecordId != null) {
            app.recordsRepository.getRecord(row.linkedRecordId)?.let { visit ->
                val t = listOfNotNull(visit.fieldValues[FieldKeys.VISIT_TYPE], visit.fieldValues[FieldKeys.DOCTOR_NAME]).joinToString(" · ")
                w.field(res.getString(R.string.linked_visit), "${date(visit.dateEpochDay, "d MMMM yyyy")} ${t}".trim(), body, colorOf(cat), inset = 8f)
            }
        }
        if (row.tags.isNotEmpty()) w.text(row.tags.joinToString("  ") { "#$it" }, small, inset = 8f)

        val attachments = app.recordsRepository.getAttachments(row.id)
        if (attachments.isNotEmpty()) {
            if (!withAttachments) {
                w.text(res.getString(R.string.report_attachments_count, attachments.size), small, inset = 8f)
            } else {
                val storage = app.attachmentStorage
                attachments.forEach { a ->
                    val file = storage.file(a.fileName)
                    if (!file.exists()) return@forEach
                    val group = visible.firstOrNull { it.key == a.fieldKey }?.let { label(it) } ?: res.getString(R.string.attachments_other)
                    w.text("$group — ${a.displayName}", small, inset = 8f, after = 2f)
                    when {
                        a.isImage -> decodeSampled(file, 1400)?.let { bmp -> w.image(bmp); bmp.recycle() }
                        a.isPdf -> {
                            val pages = runCatching { PdfPages.pageCount(file) }.getOrDefault(0)
                            for (i in 0 until minOf(pages, MAX_PDF_PAGES)) {
                                runCatching { PdfPages.render(file, i, 1100) }.getOrNull()?.let { bmp -> w.image(bmp, maxH = 700f); bmp.recycle() }
                            }
                            if (pages > MAX_PDF_PAGES) w.text(res.getString(R.string.report_more_pages, pages - MAX_PDF_PAGES), small, inset = 8f)
                        }
                    }
                }
            }
        }
        w.divider()
    }

    // ---------- texts ----------

    private fun categoryName(c: Category?): String = when (c?.builtInKey) {
        DefaultCategories.VISIT -> res.getString(R.string.category_visit)
        DefaultCategories.PHARMACY -> res.getString(R.string.category_pharmacy)
        DefaultCategories.LABS -> res.getString(R.string.category_labs)
        DefaultCategories.RADIOLOGY -> res.getString(R.string.category_radiology)
        DefaultCategories.SURGERY -> res.getString(R.string.category_surgery)
        else -> c?.name.orEmpty()
    }

    private fun colorOf(c: Category?): Int = when (c?.builtInKey) {
        DefaultCategories.VISIT -> CatVisitLight.toArgb()
        DefaultCategories.PHARMACY -> CatPharmacyLight.toArgb()
        DefaultCategories.LABS -> CatLabsLight.toArgb()
        DefaultCategories.RADIOLOGY -> CatRadiologyLight.toArgb()
        DefaultCategories.SURGERY -> CatSurgeryLight.toArgb()
        else -> (c?.color ?: 0xFF0E7490).toInt()
    }

    private fun label(f: CategoryField): String =
        f.label?.takeIf { it.isNotBlank() } ?: fieldLabelRes(f.key)?.let(res::getString) ?: f.key

    private fun choice(option: String) = when (option) {
        FieldKeys.RX_FROM_VISIT -> res.getString(R.string.rx_from_visit)
        FieldKeys.RX_OTC -> res.getString(R.string.rx_otc)
        else -> option
    }

    private fun title(row: RecordRow, cat: Category?, fields: List<CategoryField>): String {
        val keys = DefaultCategories.titleKeys[cat?.builtInKey]
            ?: fields.filter { it.type == FieldType.TEXT }.map { it.key }.take(2)
        val parts = keys.mapNotNull { row.fieldValues[it]?.trim()?.takeIf(String::isNotEmpty) }.distinct()
        val rx = row.fieldValues[FieldKeys.RX_SOURCE]?.let(::choice)
        return when {
            cat?.builtInKey == DefaultCategories.PHARMACY -> listOfNotNull(parts.firstOrNull() ?: categoryName(cat), rx).joinToString(" · ")
            parts.isEmpty() -> categoryName(cat)
            else -> parts.joinToString(" · ")
        }
    }

    private fun date(epochDay: Long, pattern: String): String =
        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(pattern, locale))

    private fun age(birth: LocalDate): String {
        val p = Period.between(birth, LocalDate.now())
        return when {
            p.years >= 1 -> res.getQuantityString(R.plurals.age_years, p.years, p.years)
            p.months >= 1 -> res.getQuantityString(R.plurals.age_months, p.months, p.months)
            p.days >= 1 -> res.getQuantityString(R.plurals.age_days, p.days, p.days)
            else -> res.getString(R.string.age_newborn)
        }
    }

    private fun periodText(r: ReportRequest): String = when {
        r.fromEpochDay == null && r.toEpochDay == null -> res.getString(R.string.report_period_all)
        else -> res.getString(
            R.string.report_period_range,
            r.fromEpochDay?.let { date(it, "d MMMM yyyy") } ?: "…",
            r.toEpochDay?.let { date(it, "d MMMM yyyy") } ?: date(LocalDate.now().toEpochDay(), "d MMMM yyyy"),
        )
    }

    private companion object {
        const val MAX_PDF_PAGES = 6
    }
}
