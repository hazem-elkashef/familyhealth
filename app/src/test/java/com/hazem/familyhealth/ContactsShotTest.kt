package com.hazem.familyhealth

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.hazem.familyhealth.ui.components.ContactsPickerSheet
import com.hazem.familyhealth.ui.util.PhoneContact
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.time.Duration

/** صورة من قائمة جهات الاتصال الحقيقية داخل التطبيق. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w360dp-h640dp-xxhdpi")
class ContactsShotTest {

    private val dir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots").apply { mkdirs() }

    private fun idle(ms: Long = 600) {
        shadowOf(Looper.getMainLooper()).idle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun draw(view: View, name: String) {
        val w = if (view.width > 0) view.width else 1080
        val h = if (view.height > 0) view.height else 1920
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        view.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun contactsSheet() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val contacts = listOf(
            PhoneContact("د. خالد سليم", "01001234567"),
            PhoneContact("مستشفى السلام", "0227890123"),
            PhoneContact("صيدلية العزبي", "0223456789"),
            PhoneContact("معمل المختبر", "01098765432"),
        )
        activity.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Color(0xFFF3F6F2)))
                    ContactsPickerSheet(contacts = contacts, onPick = {}, onDismiss = {})
                }
            }
        }
        idle(1200)
        val dlg = ShadowDialog.getLatestDialog()
        val view: View = if (dlg != null && dlg.isShowing) dlg.window!!.decorView else activity.window.decorView
        draw(view, "contacts-sheet.png")
    }
}
