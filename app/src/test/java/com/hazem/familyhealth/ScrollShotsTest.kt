package com.hazem.familyhealth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.hazem.familyhealth.data.directory.DirectoryContact
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys as K
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.ui.Routes
import com.hazem.familyhealth.ui.components.BottomNavItem
import com.hazem.familyhealth.ui.components.CurvedBottomBar
import com.hazem.familyhealth.ui.screens.directory.DirectoryScreen
import com.hazem.familyhealth.ui.screens.family.FamilyScreen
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

/** Real family and directory screens, before and after a swipe up, to show what stays fixed. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w360dp-h640dp-xxhdpi")
class ScrollShotsTest {

    private val outDir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots/scroll").apply { mkdirs() }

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

    /** Drags a finger up the screen, the way a thumb scrolls the list. */
    private fun swipeUp(root: View) {
        val x = (root.width / 2).toFloat()
        var t = SystemClock.uptimeMillis()
        root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, root.height * 0.75f, 0))
        repeat(14) { i ->
            t += 16
            pump(1)
            val y = root.height * (0.75f - (0.45f * (i + 1) / 14f))
            root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_MOVE, x, y, 0))
        }
        t += 16
        root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_UP, x, root.height * 0.30f, 0))
        pump(30)
    }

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

    @Test
    fun scrollShots() {
        val app = ApplicationProvider.getApplicationContext<FamilyHealthApp>()
        val repo = app.recordsRepository
        val fam = app.familyRepository

        runBlocking {
            pump(40)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.database.clearAllTables() }
            repo.ensureDefaults()
            fun day(d: Long) = LocalDate.now().minusDays(d).toEpochDay()
            fun born(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

            val karim = fam.save(FamilyMember(name = "كريم سليمان", relation = "self", birthDateEpochDay = born(1986, 4, 12), bloodType = "O+", chronicConditions = listOf("ضغط الدم")), null)
            val mona = fam.save(FamilyMember(name = "منى عادل", relation = "wife", birthDateEpochDay = born(1990, 9, 3), bloodType = "A+", allergies = listOf("حساسية الصدر")), null)
            val sara = fam.save(FamilyMember(name = "سارة كريم", relation = "daughter", birthDateEpochDay = born(2014, 2, 20), bloodType = "A+"), null)
            val omar = fam.save(FamilyMember(name = "عمر كريم", relation = "son", birthDateEpochDay = born(2018, 11, 7), bloodType = "O+", allergies = listOf("البنسلين")), null)
            fam.save(FamilyMember(name = "زينب سليمان", relation = "grandmother", birthDateEpochDay = born(1952, 6, 1), bloodType = "B+"), null)

            suspend fun cat(key: String) = repo.builtIn(key)!!.id
            val visit = cat(DefaultCategories.VISIT)
            val rx = cat(DefaultCategories.PHARMACY)
            val labs = cat(DefaultCategories.LABS)
            val scan = cat(DefaultCategories.RADIOLOGY)
            val surg = cat(DefaultCategories.SURGERY)

            suspend fun add(member: Long, category: Long, d: Long, values: Map<String, String>, tags: List<String> = emptyList()) =
                repo.saveRecord(MedicalRecord(memberId = member, categoryId = category, dateEpochDay = day(d), fieldValues = values, tags = tags), emptyList(), emptyList())

            add(omar, visit, 9, mapOf(K.VISIT_TYPE to "كشف أطفال", K.DOCTOR_NAME to "د. خالد سليم", K.DOCTOR_PHONE to "01001234567", K.DIAGNOSIS to "التهاب في اللوز"), listOf("التهاب_اللوز"))
            add(omar, labs, 10, mapOf(K.DOCTOR_NAME to "د. خالد سليم", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890"), listOf("التهاب_اللوز"))
            add(omar, rx, 9, mapOf(K.RX_SOURCE to K.RX_FROM_VISIT, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789"))
            add(sara, scan, 35, mapOf(K.SCAN_TYPE to "أشعة على الصدر", K.DOCTOR_NAME to "د. ريم حسن", K.CENTER_NAME to "مركز الأشعة الدولي", K.CENTER_PHONE to "0225678901"))
            add(sara, visit, 12, mapOf(K.VISIT_TYPE to "كشف أسنان", K.DOCTOR_NAME to "د. ريم حسن", K.DOCTOR_PHONE to "01223344556", K.DIAGNOSIS to "تسوس بسيط"))
            add(mona, visit, 6, mapOf(K.VISIT_TYPE to "كشف باطنة", K.DOCTOR_NAME to "د. هالة منصور", K.DOCTOR_PHONE to "01234567890", K.DIAGNOSIS to "متابعة دورية"))
            add(mona, labs, 5, mapOf(K.DOCTOR_NAME to "د. هالة منصور", K.LAB_NAME to "معمل التحاليل الحديث", K.LAB_PHONE to "0224567890"))
            add(karim, rx, 3, mapOf(K.RX_SOURCE to K.RX_OTC, K.PHARMACY_NAME to "صيدلية الحي", K.PHARMACY_PHONE to "0233456789"))
            add(karim, surg, 55, mapOf(K.SURGERY_TYPE to "منظار ركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.HOSPITAL to "مستشفى السلام", K.HOSPITAL_PHONE to "0227890123"), listOf("إصابة_الركبة"))

            listOf(
                DirectoryContact(name = "د. أيمن فؤاد", type = "doctor", specialty = "عظام", phones = listOf("01012345678")),
                DirectoryContact(name = "مستشفى السلام", type = "hospital", phones = listOf("0227890123")),
                DirectoryContact(name = "معمل التحاليل الحديث", type = "lab", phones = listOf("0224567890")),
                DirectoryContact(name = "صيدلية الحي", type = "pharmacy", phones = listOf("0233456789")),
                DirectoryContact(name = "مركز الأشعة الدولي", type = "radiology", phones = listOf("0225678901")),
            ).forEach { app.directoryRepository.save(it) }
        }

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.setContent {
            FamilyHealthTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Frame(Routes.FAMILY) { FamilyScreen({}, {}, {}) }
                }
            }
        }
        capture(activity, "family-top.png")
        swipeUp(activity.window.decorView)
        capture(activity, "family-scrolled.png")

        activity.setContent {
            FamilyHealthTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Frame(Routes.DIRECTORY) { DirectoryScreen({}, {}, {}) }
                }
            }
        }
        capture(activity, "directory-top.png")
        swipeUp(activity.window.decorView)
        capture(activity, "directory-scrolled.png")
    }
}
