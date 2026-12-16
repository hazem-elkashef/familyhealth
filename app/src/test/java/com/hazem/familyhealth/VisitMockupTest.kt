package com.hazem.familyhealth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.hazem.familyhealth.ui.components.SectionLabel
import com.hazem.familyhealth.ui.theme.FamilyHealthTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Mockups only: the visit form with the new «مكان الكشف» block and the one-tap
 * "from contacts" button, plus the contact picker it opens. Nothing is wired into the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w400dp-h888dp-xxhdpi")
class VisitMockupTest {

    private val outDir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots/visit").apply { mkdirs() }

    private fun pump(times: Int = 25) {
        repeat(times) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun capture(activity: ComponentActivity, name: String) {
        pump(40)
        val root: View = activity.window.decorView
        val w = if (root.width > 0) root.width else 1200
        val h = if (root.height > 0) root.height else 2664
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

    // ---------- proposed pieces ----------

    /** A phone field with the one-tap contacts button as its trailing icon. */
    @Composable
    private fun PhoneFieldWithContacts(
        label: String,
        value: String,
        imported: Boolean = false,
        whatsapp: Boolean = false,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            label = { Text(label) },
            singleLine = true,
            leadingIcon = {
                Icon(if (whatsapp) Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Call, contentDescription = null)
            },
            trailingIcon = {
                IconButton(onClick = {}) {
                    Icon(
                        Icons.Outlined.PersonSearch,
                        contentDescription = "من جهات الاتصال",
                        tint = if (imported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            supportingText = {
                Text(
                    if (imported) "تم الاستيراد من جهات الاتصال" else "اكتب الرقم أو اختاره من جهات الاتصال",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @Composable
    private fun PlainField(label: String, value: String, multiline: Boolean = false) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            label = { Text(label) },
            singleLine = !multiline,
            minLines = if (multiline) 2 else 1,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
    @Composable
    private fun VisitForm(showPicker: Boolean) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("كشف طبي", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null) } },
                actions = { Text("حفظ", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 16.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("عمر كريم · الابن", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlainField("التاريخ", "16 ديسمبر 2026")
                SectionLabel("نوع الكشف")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("كشف أطفال", "كشف باطنة", "كشف أسنان", "كشف عظام").forEachIndexed { i, s ->
                        FilterChip(
                            selected = i == 0,
                            onClick = {},
                            label = { Text(s) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
                PlainField("سبب الزيارة", "سخونية وكحة من يومين")

                // ---------- the new block ----------
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مكان الكشف", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "لو الكشف عند دكتور في عيادته: اسم الدكتور ورقمه. ولو في مستشفى: اسم المستشفى ورقمه مطلوبين.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PlainField("اسم الدكتور", "د. خالد سليم")
                PhoneFieldWithContacts("رقم تليفون الدكتور", "01001234567", imported = true)
                PlainField("اسم المستشفى", "مستشفى السلام")
                PhoneFieldWithContacts("رقم تليفون المستشفى", "0227890123")
                Text(
                    "زرار «من جهات الاتصال» بيجيب الاسم والرقم مع بعض، والرقم بيتحفظ في الدليل باسمه ونوعه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                PlainField("التشخيص", "التهاب في اللوز")
                Spacer(Modifier.height(24.dp))
            }
        }

        if (showPicker) {
            // Drawn inside the same layout (a real sheet is a separate window the capture would miss):
            // dim layer + the contact list, exactly how the picker would sit over the form.
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                ) {
                    Column(
                        Modifier.padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("اختر من جهات الاتصال", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "الاسم والرقم بيتنقلوا مرة واحدة، والرقم بيتسجل في الدليل كمان.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        listOf(
                            "د. خالد سليم" to "01001234567",
                            "مستشفى السلام" to "0227890123",
                            "معمل التحاليل الحديث" to "0224567890",
                            "د. هالة منصور" to "01234567890",
                        ).forEach { (name, number) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                        Text(number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun visitMockups() {
        val app = ApplicationProvider.getApplicationContext<FamilyHealthApp>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        fun render(name: String, picker: Boolean) {
            activity.setContent {
                FamilyHealthTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { VisitForm(picker) }
                }
            }
            capture(activity, name)
        }

        render("visit-form.png", false)
        render("visit-picker.png", true)
    }
}
