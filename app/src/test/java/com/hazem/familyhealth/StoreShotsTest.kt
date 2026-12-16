package com.hazem.familyhealth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.records.Attachment
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys as K
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.ui.Routes
import com.hazem.familyhealth.ui.components.BottomNavItem
import com.hazem.familyhealth.ui.components.CurvedBottomBar
import com.hazem.familyhealth.ui.report.ReportScreen
import com.hazem.familyhealth.ui.screens.family.FamilyScreen
import com.hazem.familyhealth.ui.screens.records.CategoryRecordsScreen
import com.hazem.familyhealth.ui.screens.home.HomeScreen
import com.hazem.familyhealth.ui.screens.member.MemberProfileScreen
import com.hazem.familyhealth.ui.screens.records.AttachmentViewerScreen
import com.hazem.familyhealth.ui.screens.records.RecordDetailScreen
import com.hazem.familyhealth.ui.screens.settings.SettingsScreen
import com.hazem.familyhealth.ui.security.LockScreen
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Renders the real app screens to PNG files for the Play Store listing.
 * Not a correctness test: it seeds a fictional family (no real names or photos) and
 * screenshots each screen at 1080x1920.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w360dp-h640dp-xxhdpi")
class StoreShotsTest {

    private val outDir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots/raw").apply { mkdirs() }
    private val demoDir = File("/downloads/fh-shots")

    private fun pump(times: Int = 25) {
        repeat(times) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun capture(activity: ComponentActivity, name: String) {
        pump(40)
        val root: View = activity.window.decorView
        val w = if (root.width > 0) root.width else 1080
        val h = if (root.height > 0) root.height else 1920
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, w, h)
        pump(20)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        root.draw(Canvas(bmp))
        File(outDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${w}x$h")
    }

    private fun shot(activity: ComponentActivity, name: String, content: @Composable () -> Unit) {
        activity.setContent {
            FamilyHealthTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { content() }
            }
        }
        capture(activity, name)
    }

    private fun demoFile(app: FamilyHealthApp, src: String, name: String, mime: String): Attachment? {
        val from = File(demoDir, src)
        if (!from.exists()) return null
        val to = app.attachmentStorage.file(name)
        from.copyTo(to, overwrite = true)
        return Attachment(recordId = 0, fieldKey = "file", fileName = name, mimeType = mime, displayName = name, sizeBytes = to.length())
    }

    /** Wraps a tab screen in the app's real scaffold: the curved bottom bar with its + button. */
    @Composable
    private fun Frame(route: String, content: @Composable () -> Unit) {
        val items = listOf(
            BottomNavItem(Routes.HOME, stringResource(R.string.nav_home), Icons.Outlined.Home, Icons.Filled.Home),
            BottomNavItem(Routes.FAMILY, stringResource(R.string.nav_family), Icons.Outlined.Groups, Icons.Filled.Groups),
            BottomNavItem(Routes.CATEGORIES, stringResource(R.string.nav_categories), Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
            BottomNavItem(Routes.DIRECTORY, stringResource(R.string.nav_directory), Icons.Outlined.ContactPhone, Icons.Filled.ContactPhone),
        )
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            bottomBar = { CurvedBottomBar(items, route, {}, {}) },
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) { content() }
        }
    }

    private fun renderIcon(app: FamilyHealthApp) {
        val d = app.getDrawable(R.mipmap.ic_launcher) ?: return
        val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        d.setBounds(0, 0, 512, 512)
        d.draw(c)
        File(outDir, "icon-512.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT icon-512.png 512x512")
    }

    @Test
    fun storeShots() {
        val app = ApplicationProvider.getApplicationContext<FamilyHealthApp>()
        val repo = app.recordsRepository
        val fam = app.familyRepository

        var karim = 0L
        var omar = 0L
        var labRecord = 0L

        pump(40)
        runBlocking {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.database.clearAllTables() }
            repo.ensureDefaults()
            fun day(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).toEpochDay()
            fun born(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

            karim = fam.save(FamilyMember(name = "كريم سليمان", relation = "self", birthDateEpochDay = born(1986, 4, 12), bloodType = "O+", chronicConditions = listOf("ضغط الدم")), null)
            val mona = fam.save(FamilyMember(name = "منى عادل", relation = "wife", birthDateEpochDay = born(1990, 9, 3), bloodType = "A+", allergies = listOf("حساسية الصدر")), null)
            val sara = fam.save(FamilyMember(name = "سارة كريم", relation = "daughter", birthDateEpochDay = born(2014, 2, 20), bloodType = "A+"), null)
            omar = fam.save(FamilyMember(name = "عمر كريم", relation = "son", birthDateEpochDay = born(2018, 11, 7), bloodType = "O+", allergies = listOf("البنسلين")), null)

            suspend fun cat(key: String) = repo.builtIn(key)!!.id
            val visit = cat(DefaultCategories.VISIT)
            val rx = cat(DefaultCategories.PHARMACY)
            val labs = cat(DefaultCategories.LABS)
            val scan = cat(DefaultCategories.RADIOLOGY)
            val surg = cat(DefaultCategories.SURGERY)

            suspend fun add(member: Long, category: Long, daysAgo: Long, values: Map<String, String>, tags: List<String> = emptyList(), link: Long? = null, files: List<Attachment> = emptyList()): Long =
                repo.saveRecord(MedicalRecord(memberId = member, categoryId = category, dateEpochDay = day(daysAgo), fieldValues = values, tags = tags, linkedRecordId = link), files, emptyList())

            val flu = listOf("التهاب_اللوز")
            val omarVisit = add(
                omar, visit, 9,
                mapOf(K.VISIT_TYPE to "كشف أطفال", K.DOCTOR_NAME to "د. خالد سليم", K.DIAGNOSIS to "التهاب في اللوز", K.VISIT_REASON to "سخونية وكحة من يومين", K.DOCTOR_PHONE to "01001234567"),
                flu, files = listOfNotNull(demoFile(app, "demo-report.pdf", "تقرير-الكشف.pdf", "application/pdf")),
            )
            add(omar, rx, 9, mapOf(K.RX_SOURCE to K.RX_FROM_VISIT, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789", K.PHARMACY_WHATSAPP to "01112345678"), flu, link = omarVisit)
            labRecord = add(
                omar, labs, 10,
                mapOf(K.DOCTOR_NAME to "د. خالد سليم", K.SPECIALTY to "أطفال", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890", K.NOTES to "صورة دم كاملة — الهيموجلوبين ١٢٫٤، كرات الدم البيضاء ١١٫٢"),
                flu, files = listOfNotNull(demoFile(app, "demo-lab.jpg", "تحليل-صورة-دم.jpg", "image/jpeg")),
            )
            add(sara, scan, 35, mapOf(K.SCAN_TYPE to "أشعة على الصدر", K.DOCTOR_NAME to "د. خالد سليم", K.SPECIALTY to "أطفال", K.CENTER_NAME to "مركز الأشعة الدولي", K.CENTER_PHONE to "0225678901"))
            add(sara, visit, 120, mapOf(K.VISIT_TYPE to "كشف أسنان", K.DOCTOR_NAME to "د. ريم حسن", K.DOCTOR_PHONE to "01223344556", K.DIAGNOSIS to "تسوس بسيط"))
            add(mona, visit, 22, mapOf(K.VISIT_TYPE to "كشف باطنة", K.DOCTOR_NAME to "د. هالة منصور", K.DOCTOR_PHONE to "01234567890", K.DIAGNOSIS to "متابعة دورية"))
            add(mona, labs, 21, mapOf(K.DOCTOR_NAME to "د. هالة منصور", K.SPECIALTY to "باطنة", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890"))
            val knee = listOf("إصابة_الركبة")
            add(karim, visit, 70, mapOf(K.VISIT_TYPE to "كشف عظام", K.DOCTOR_NAME to "د. أيمن فؤاد", K.SPECIALTY to "عظام", K.DOCTOR_PHONE to "01012345678", K.DIAGNOSIS to "قطع في الغضروف الهلالي"), knee)
            add(karim, scan, 68, mapOf(K.SCAN_TYPE to "رنين على الركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.CENTER_NAME to "مركز الأشعة الدولي", K.CENTER_PHONE to "0225678901"), knee)
            add(karim, surg, 55, mapOf(K.SURGERY_TYPE to "منظار ركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.SPECIALTY to "عظام", K.HOSPITAL to "مستشفى السلام", K.HOSPITAL_PHONE to "0227890123"), knee)
            add(karim, rx, 3, mapOf(K.RX_SOURCE to K.RX_OTC, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789", K.PHARMACY_WHATSAPP to "01112345678"))

            app.appLock.setPin("1234")
            println("SEEDED karim=$karim omar=$omar lab=$labRecord labsCat=$labs")
        }

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        renderIcon(app)
        shot(activity, "01-home.png") { Frame(Routes.HOME) { HomeScreen({}, {}, {}, {}, {}) } }
        shot(activity, "02-family.png") { Frame(Routes.FAMILY) { FamilyScreen({}, {}, {}) } }
        shot(activity, "03-member.png") { MemberProfileScreen(karim, {}, {}, {}, {}, {}) }
        shot(activity, "04-records.png") { CategoryRecordsScreen(runBlocking { repo.builtIn(DefaultCategories.LABS)!!.id }, {}, {}, {}, {}) }
        shot(activity, "05-record-detail.png") { RecordDetailScreen(labRecord, {}, {}, {}, {}, { _, _, _ -> }) }
        shot(activity, "06-viewer-image.png") { AttachmentViewerScreen("تحليل-صورة-دم.jpg", "image/jpeg", "تحليل-صورة-دم.jpg") {} }
        shot(activity, "08-report.png") { ReportScreen(karim, null, {}, { _, _ -> }) }
        shot(activity, "09-settings.png") { SettingsScreen(app.settings, {}, {}, {}, {}) }
        shot(activity, "10-lock.png") { LockScreen(app.appLock) }
    }
}
