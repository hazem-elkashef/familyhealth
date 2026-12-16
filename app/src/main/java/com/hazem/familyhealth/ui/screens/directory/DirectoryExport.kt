package com.hazem.familyhealth.ui.screens.directory

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.hazem.familyhealth.R
import com.hazem.familyhealth.ui.report.PdfWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** One directory card, already turned into display text (names, labels, dates). */
data class ExportRow(
    val name: String,
    val type: String,
    val specialty: String,
    val phones: List<String>,
    val whatsapps: List<String>,
    val members: List<String>,
    val lastVisit: String,
    val notes: String,
)

/** Exports the medical directory as CSV (opens in Excel / Google Sheets) or as a PDF. */
object DirectoryExport {

    private fun outFile(context: Context, ext: String): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        dir.listFiles()?.filter { it.name.startsWith("FamilyHealth_Directory") }?.forEach { it.delete() }
        return File(dir, "FamilyHealth_Directory_${LocalDate.now()}.$ext")
    }

    suspend fun csv(context: Context, rows: List<ExportRow>): File = withContext(Dispatchers.IO) {
        val r = context.resources
        val header = listOf(
            r.getString(R.string.contact_name), r.getString(R.string.contact_type), r.getString(R.string.field_specialty),
            r.getString(R.string.contact_phones), r.getString(R.string.contact_whatsapps),
            r.getString(R.string.report_members), r.getString(R.string.export_last_visit), r.getString(R.string.field_notes),
        )
        fun cell(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
        val file = outFile(context, "csv")
        file.outputStream().bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("﻿") // BOM so Excel shows Arabic correctly
            w.write(header.joinToString(",") { cell(it) }); w.write("\r\n")
            rows.forEach { row ->
                w.write(
                    listOf(
                        row.name, row.type, row.specialty,
                        row.phones.joinToString(" / "), row.whatsapps.joinToString(" / "),
                        row.members.joinToString("، "), row.lastVisit, row.notes,
                    ).joinToString(",") { cell(it) },
                )
                w.write("\r\n")
            }
        }
        file
    }

    suspend fun pdf(context: Context, rows: List<ExportRow>): File = withContext(Dispatchers.IO) {
        val r = context.resources
        val locale = r.configuration.locales[0]
        val rtl = r.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        val regular = ResourcesCompat.getFont(context, R.font.tajawal_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: Typeface.DEFAULT_BOLD
        val generated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy  HH:mm", locale))
        val w = PdfWriter(rtl, regular, bold) { page -> r.getString(R.string.report_footer, generated, page) }
        val primary = 0xFF0E7490.toInt()
        val ink = 0xFF1E293B.toInt()
        val muted = 0xFF475569.toInt()
        try {
            w.newPage()
            w.text(r.getString(R.string.app_name), w.paint(10f, muted, isBold = true), after = 2f)
            w.text(r.getString(R.string.directory_title), w.paint(20f, primary, isBold = true), after = 4f)
            w.text(r.getQuantityString(R.plurals.contacts_count, rows.size, rows.size), w.paint(9f, muted), after = 10f)
            val name = w.paint(12.5f, ink, isBold = true)
            val body = w.paint(10.5f, ink)
            val small = w.paint(9f, muted)
            rows.groupBy { it.type }.forEach { (type, group) ->
                w.band("$type  (${group.size})", primary)
                group.forEach { row ->
                    w.ensure(50f)
                    w.text(row.name, name, after = 2f)
                    if (row.specialty.isNotBlank()) w.text(row.specialty, small, after = 2f)
                    if (row.phones.isNotEmpty()) w.field(r.getString(R.string.contact_phones), row.phones.joinToString("  ·  "), body, primary)
                    if (row.whatsapps.isNotEmpty()) w.field(r.getString(R.string.contact_whatsapps), row.whatsapps.joinToString("  ·  "), body, 0xFF128C7E.toInt())
                    if (row.members.isNotEmpty()) w.field(r.getString(R.string.report_members), row.members.joinToString("، "), body, primary)
                    if (row.lastVisit.isNotBlank()) w.field(r.getString(R.string.export_last_visit), row.lastVisit, body, primary)
                    if (row.notes.isNotBlank()) w.text(row.notes, small)
                    w.divider()
                }
            }
            val file = outFile(context, "pdf")
            w.writeTo(file)
            file
        } catch (t: Throwable) {
            w.close()
            throw t
        }
    }
}
