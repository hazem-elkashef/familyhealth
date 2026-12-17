package com.hazem.familyhealth

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.ui.screens.records.RecordEditScreen
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import java.time.LocalDate

/** صورة من شاشة تعديل كشف طبي الحقيقية، بالوضع الليلي، بقيم حقيقية. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w360dp-h800dp-xxhdpi")
class VisitFormShotTest {

    private val dir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots").apply { mkdirs() }

    private fun idle(ms: Long = 800) {
        shadowOf(Looper.getMainLooper()).idle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun shot(activity: Activity, name: String) {
        val view: View = activity.window.decorView
        val w = if (view.width > 0) view.width else 1080
        val h = if (view.height > 0) view.height else 2400
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.BLACK)
        view.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun visitFormDark() {
        val app = RuntimeEnvironment.getApplication() as FamilyHealthApp
        var memberId = 0L
        var categoryId = 0L
        var recordId = 0L
        runBlocking {
            app.recordsRepository.ensureDefaults()
            app.recordsRepository.ensureBuiltInFields()
            val cat = app.recordsRepository.builtIn("visit")
            categoryId = cat?.id ?: 0L
            memberId = app.familyRepository.save(
                FamilyMember(name = "محمد حازم فتحي", relation = "son", birthDateEpochDay = LocalDate.of(2015, 5, 1).toEpochDay()),
                null,
            )
            val rec = MedicalRecord(
                memberId = memberId,
                categoryId = categoryId,
                dateEpochDay = LocalDate.now().toEpochDay(),
                fieldValues = linkedMapOf(
                    "visit_type" to "كشف",
                    "doctor_name" to "د. خالد سليم",
                    "doctor_phone" to "01001234567",
                    "hospital" to "مستشفى هالة أبو زيد",
                    "hospital_phone" to "0226950980",
                    "diagnosis" to "التهاب في الحلق",
                    "visit_reason" to "حرارة منذ يومين",
                ),
            )
            recordId = app.recordsRepository.saveRecord(rec, emptyList(), emptyList())
        }
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        fun render(dark: Boolean, name: String) {
        activity.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FamilyHealthTheme(darkTheme = dark) {
                    RecordEditScreen(
                        recordId = recordId,
                        memberId = memberId,
                        categoryId = categoryId,
                        onBack = {},
                        onSaved = {},
                        onOpenFile = { _, _, _ -> },
                    )
                }
            }
        }
        idle(2000)
        shot(activity, name)
        }
        render(true, "visit-form-dark.png")
        render(false, "visit-form-light.png")
    }
}
