package com.hazem.familyhealth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.records.Attachment
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys as K
import com.hazem.familyhealth.data.records.MedicalRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

/**
 * DEBUG BUILDS ONLY: fills an empty app with a fictional family, so the app's screens can be
 * filmed for promo videos without showing anyone's real data. Never runs if any member exists,
 * and never ships: release builds use the no-op in src/release.
 */
object DemoSeed {

    fun seedIfEmpty(app: FamilyHealthApp) {
        app.appScope.launch {
            app.recordsRepository.ensureDefaults()
            if (app.database.familyMemberDao().observeAll().first().isNotEmpty()) return@launch
            withContext(Dispatchers.Main) { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar")) }
            seed(app)
        }
    }

    private fun day(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).toEpochDay()
    private fun born(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    private suspend fun seed(app: FamilyHealthApp) {
        val fam = app.familyRepository
        val karim = fam.save(FamilyMember(name = "كريم سليمان", relation = "self", birthDateEpochDay = born(1986, 4, 12), bloodType = "O+", chronicConditions = listOf("ضغط الدم")), null)
        val mona = fam.save(FamilyMember(name = "منى عادل", relation = "wife", birthDateEpochDay = born(1990, 9, 3), bloodType = "A+", allergies = listOf("حساسية الصدر")), null)
        val sara = fam.save(FamilyMember(name = "سارة كريم", relation = "daughter", birthDateEpochDay = born(2014, 2, 20), bloodType = "A+"), null)
        val omar = fam.save(FamilyMember(name = "عمر كريم", relation = "son", birthDateEpochDay = born(2018, 11, 7), bloodType = "O+", allergies = listOf("البنسلين")), null)

        val repo = app.recordsRepository
        suspend fun cat(key: String) = repo.builtIn(key)!!.id
        val visit = cat(DefaultCategories.VISIT); val rx = cat(DefaultCategories.PHARMACY)
        val labs = cat(DefaultCategories.LABS); val scan = cat(DefaultCategories.RADIOLOGY); val surg = cat(DefaultCategories.SURGERY)

        suspend fun add(member: Long, category: Long, daysAgo: Long, values: Map<String, String>, tags: List<String> = emptyList(), link: Long? = null, files: List<Attachment> = emptyList()) =
            repo.saveRecord(MedicalRecord(memberId = member, categoryId = category, dateEpochDay = day(daysAgo), fieldValues = values, tags = tags, linkedRecordId = link), files, emptyList())

        val flu = listOf("التهاب_اللوز")
        val omarVisit = add(omar, visit, 9, mapOf(K.VISIT_TYPE to "كشف أطفال", K.DOCTOR_NAME to "د. خالد سليم", K.DIAGNOSIS to "التهاب في اللوز", K.VISIT_REASON to "سخونية وكحة من يومين", K.DOCTOR_PHONE to "01001234567"), flu,
            files = listOf(doc(app, "prescription", "روشتة د. خالد سليم", listOf("د. خالد سليم — أخصائي طب الأطفال", "", "المريض: عمر كريم", "", "١- مضاد حيوي شراب — ٥ مل كل ١٢ ساعة", "٢- خافض حرارة — عند اللزوم", "٣- غسول للحلق — ٣ مرات يوميًا"))))
        add(omar, rx, 9, mapOf(K.RX_SOURCE to K.RX_FROM_VISIT, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789", K.PHARMACY_WHATSAPP to "01112345678"), flu, link = omarVisit)
        add(omar, labs, 10, mapOf(K.DOCTOR_NAME to "د. خالد سليم", K.SPECIALTY to "أطفال", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890"), flu,
            files = listOf(doc(app, "lab_result", "نتيجة صورة الدم", listOf("معمل التحاليل الحديث", "", "صورة دم كاملة — CBC", "", "الهيموجلوبين: ١٢٫٤", "كرات الدم البيضاء: ١١٫٢", "الصفائح: ٢٨٠"))))
        add(sara, scan, 35, mapOf(K.SCAN_TYPE to "أشعة على الصدر", K.DOCTOR_NAME to "د. خالد سليم", K.SPECIALTY to "أطفال", K.CENTER_NAME to "مركز الأشعة الدولي", K.CENTER_PHONE to "0225678901"))
        add(sara, visit, 120, mapOf(K.VISIT_TYPE to "كشف أسنان", K.DOCTOR_NAME to "د. ريم حسن", K.DOCTOR_PHONE to "01223344556", K.DIAGNOSIS to "تسوس بسيط"))
        add(mona, visit, 22, mapOf(K.VISIT_TYPE to "كشف باطنة", K.DOCTOR_NAME to "د. هالة منصور", K.DOCTOR_PHONE to "01234567890", K.DIAGNOSIS to "متابعة دورية"))
        add(mona, labs, 21, mapOf(K.DOCTOR_NAME to "د. هالة منصور", K.SPECIALTY to "باطنة", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890"))
        val knee = listOf("إصابة_الركبة")
        add(karim, visit, 70, mapOf(K.VISIT_TYPE to "كشف عظام", K.DOCTOR_NAME to "د. أيمن فؤاد", K.SPECIALTY to "عظام", K.DOCTOR_PHONE to "01012345678", K.DIAGNOSIS to "قطع في الغضروف الهلالي"), knee)
        add(karim, scan, 68, mapOf(K.SCAN_TYPE to "رنين على الركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.CENTER_NAME to "مركز الأشعة الدولي", K.CENTER_PHONE to "0225678901"), knee)
        add(karim, surg, 55, mapOf(K.SURGERY_TYPE to "منظار ركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.SPECIALTY to "عظام", K.HOSPITAL to "مستشفى السلام", K.HOSPITAL_PHONE to "0227890123"), knee)
        add(karim, rx, 3, mapOf(K.RX_SOURCE to K.RX_OTC, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789", K.PHARMACY_WHATSAPP to "01112345678"))
    }

    /** Draws a simple paper document and stores it like an imported photo. */
    private fun doc(app: FamilyHealthApp, fieldKey: String, title: String, lines: List<String>): Attachment {
        val w = 1000; val h = 1300
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(251, 248, 241))
        val band = Paint().apply { color = Color.rgb(14, 116, 144) }
        c.drawRect(0f, 0f, w.toFloat(), 120f, band)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT; color = Color.WHITE; textSize = 52f; typeface = Typeface.DEFAULT_BOLD }
        c.drawText(title, w - 60f, 82f, p)
        p.color = Color.rgb(30, 41, 59); p.textSize = 40f; p.typeface = Typeface.DEFAULT
        lines.forEachIndexed { i, s -> c.drawText(s, w - 60f, 230f + i * 72f, p) }
        val name = "${UUID.randomUUID()}.webp"
        val f = File(app.attachmentStorage.file(name).parentFile, name)
        @Suppress("DEPRECATION")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.WEBP, 85, it) }
        return Attachment(recordId = 0, fieldKey = fieldKey, fileName = name, mimeType = "image/webp", displayName = "$title.webp", sizeBytes = f.length())
    }
}
