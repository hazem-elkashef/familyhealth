package com.hazem.familyhealth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.hazem.familyhealth.data.backup.BackupState
import com.hazem.familyhealth.data.family.FamilyMember
import com.hazem.familyhealth.data.family.firstName
import com.hazem.familyhealth.data.family.relationType
import com.hazem.familyhealth.data.records.DefaultCategories
import com.hazem.familyhealth.data.records.FieldKeys as K
import com.hazem.familyhealth.data.records.MedicalRecord
import com.hazem.familyhealth.ui.backup.BackupCloudIcon
import com.hazem.familyhealth.ui.components.AppLogo
import com.hazem.familyhealth.ui.components.SectionHeader
import com.hazem.familyhealth.ui.family.MemberAvatar
import com.hazem.familyhealth.ui.family.relationLabel
import com.hazem.familyhealth.ui.records.CategoryChips
import com.hazem.familyhealth.ui.records.RecordCard
import com.hazem.familyhealth.ui.records.rememberLookups
import com.hazem.familyhealth.ui.screens.home.HomeScreen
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
 * Mockups only - nothing here is wired into the app.
 * Renders (a) the current home screen and (b) the proposed home screen with a fixed top
 * (five members + chips stay put), a member tap used as a filter, and tighter spacing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rSA-w400dp-h888dp-xxhdpi")
class HomeMockupTest {

    private val outDir = File(System.getProperty("shot.dir") ?: "/downloads/fh-shots/mockup").apply { mkdirs() }

    private fun pump(times: Int = 25) {
        repeat(times) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun capture(activity: ComponentActivity, name: String) {
        pump(45)
        val root: View = activity.window.decorView
        val w = if (root.width > 0) root.width else 1200
        val h = if (root.height > 0) root.height else 2664
        root.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, w, h)
        pump(25)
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

    // ---------- proposed pieces ----------

    /** One member in the fixed strip. Tapping it filters the list; it never opens the profile. */
    @Composable
    private fun MemberCell(member: FamilyMember, selected: Boolean, cellWidth: Dp, avatar: Dp, onClick: () -> Unit) {
        val ring = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
        Column(
            modifier = Modifier
                .width(cellWidth)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onClick)
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .border(if (selected) 3.dp else 2.dp, ring, CircleShape)
                    .padding(3.dp),
            ) {
                MemberAvatar(member.photoFileName, member.relationType, size = avatar)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                member.firstName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else null,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                relationLabel(member),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ProposedHome(selectedMember: Long?, scrolled: Int) {
        val app = appContainerMock()
        val recent by remember { app.recordsRepository.recent(100) }
            .collectAsStateWithLifecycle(initialValue = null)
        val categories by app.recordsRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
        val members by app.familyRepository.members.collectAsStateWithLifecycle<List<FamilyMember>?>(initialValue = null)
        val lookups = rememberLookups()
        var member by remember { mutableStateOf(selectedMember) }
        var chip by remember { mutableStateOf<Long?>(null) }
        val state = rememberLazyListState(initialFirstVisibleItemIndex = scrolled)

        Column(Modifier.fillMaxSize()) {
            // ----- fixed: app bar -----
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { BackupCloudIcon(BackupState.UP_TO_DATE) }
                    IconButton(onClick = {}) { Icon(Icons.Outlined.Settings, contentDescription = null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
            // ----- fixed: five members -----
            SectionHeader(
                title = stringResource(R.string.home_family_section),
                actionLabel = stringResource(R.string.home_add_member),
                actionIcon = Icons.Outlined.PersonAddAlt,
                onAction = {},
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 2.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                members.orEmpty().forEach { m ->
                    MemberCell(m, m.id == member, cellWidth = 72.dp, avatar = 54.dp) { member = if (member == m.id) null else m.id }
                }
            }
            // ----- fixed: recent section + chips, tighter gap -----
            SectionHeader(
                title = stringResource(R.string.home_recent_section),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
            )
            CategoryChips(categories = categories, selectedId = chip, onSelected = { chip = it })
            Spacer(Modifier.height(4.dp))
            // ----- scrolling: records only -----
            val rows = recent.orEmpty()
                .filter { member == null || it.memberId == member }
                .filter { chip == null || it.categoryId == chip }
            LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                items(rows.size, key = { "r-${rows[it].id}" }) { i ->
                    RecordCard(
                        row = rows[i],
                        lookups = lookups,
                        onClick = {},
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }

    @Composable
    private fun appContainerMock(): FamilyHealthApp =
        androidx.compose.ui.platform.LocalContext.current.applicationContext as FamilyHealthApp

    // ---------- test ----------

    @Test
    fun homeMockups() {
        val app = ApplicationProvider.getApplicationContext<FamilyHealthApp>()
        val repo = app.recordsRepository
        val fam = app.familyRepository

        var omarId = 0L
        var omar = 0L
        runBlocking {
            pump(40)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.database.clearAllTables() }
            repo.ensureDefaults()
            fun day(d: Long) = LocalDate.now().minusDays(d).toEpochDay()
            fun born(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

            val karim = fam.save(FamilyMember(name = "كريم سليمان", relation = "self", birthDateEpochDay = born(1986, 4, 12), bloodType = "O+", chronicConditions = listOf("ضغط الدم")), null)
            val mona = fam.save(FamilyMember(name = "منى عادل", relation = "wife", birthDateEpochDay = born(1990, 9, 3), bloodType = "A+", allergies = listOf("حساسية الصدر")), null)
            val sara = fam.save(FamilyMember(name = "سارة كريم", relation = "daughter", birthDateEpochDay = born(2014, 2, 20), bloodType = "A+"), null)
            omar = fam.save(FamilyMember(name = "عمر كريم", relation = "son", birthDateEpochDay = born(2018, 11, 7), bloodType = "O+", allergies = listOf("البنسلين")), null)
            fam.save(FamilyMember(name = "زينب سليمان", relation = "grandmother", birthDateEpochDay = born(1952, 6, 1), bloodType = "B+"), null)

            suspend fun cat(key: String) = repo.builtIn(key)!!.id
            val visit = cat(DefaultCategories.VISIT)
            val rx = cat(DefaultCategories.PHARMACY)
            val labs = cat(DefaultCategories.LABS)
            val scan = cat(DefaultCategories.RADIOLOGY)
            val surg = cat(DefaultCategories.SURGERY)

            suspend fun add(member: Long, category: Long, d: Long, values: Map<String, String>, tags: List<String> = emptyList()) =
                repo.saveRecord(MedicalRecord(memberId = member, categoryId = category, dateEpochDay = day(d), fieldValues = values, tags = tags), emptyList(), emptyList())

            add(omar, visit, 9, mapOf(K.VISIT_TYPE to "كشف أطفال", K.DOCTOR_NAME to "د. خالد سليم", K.DIAGNOSIS to "التهاب في اللوز"), listOf("التهاب_اللوز"))
            add(omar, labs, 10, mapOf(K.DOCTOR_NAME to "د. خالد سليم", K.LAB_NAME to "معمل التحاليل الحديث"), listOf("التهاب_اللوز"))
            add(omar, rx, 9, mapOf(K.RX_SOURCE to K.RX_FROM_VISIT, K.PHARMACY_NAME to "صيدلية الحي"), listOf("التهاب_اللوز"))
            add(sara, scan, 35, mapOf(K.SCAN_TYPE to "أشعة على الصدر", K.DOCTOR_NAME to "د. خالد سليم", K.CENTER_NAME to "مركز الأشعة الدولي"))
            add(sara, visit, 12, mapOf(K.VISIT_TYPE to "كشف أسنان", K.DOCTOR_NAME to "د. ريم حسن", K.DIAGNOSIS to "تسوس بسيط"))
            add(mona, visit, 6, mapOf(K.VISIT_TYPE to "كشف باطنة", K.DOCTOR_NAME to "د. هالة منصور", K.DIAGNOSIS to "متابعة دورية"))
            add(mona, labs, 5, mapOf(K.DOCTOR_NAME to "د. هالة منصور", K.LAB_NAME to "معمل التحاليل الحديث"))
            add(karim, rx, 3, mapOf(K.RX_SOURCE to K.RX_OTC, K.PHARMACY_NAME to "صيدلية الحي"))
            add(karim, surg, 55, mapOf(K.SURGERY_TYPE to "منظار ركبة", K.DOCTOR_NAME to "د. أيمن فؤاد", K.HOSPITAL to "مستشفى السلام"), listOf("إصابة_الركبة"))
            omarId = omar
            println("MOCKSEED omar=$omarId")
        }

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        // what he has today
        shot(activity, "home-current.png") { HomeScreen({}, {}, {}, {}, {}) }
        // proposed: five members, chips fixed, tighter spacing, nothing scrolled
        shot(activity, "home-new-rest.png") { ProposedHome(selectedMember = null, scrolled = 0) }
        // proposed: عمر tapped as a filter, list scrolled - top stays put
        shot(activity, "home-new-scrolled.png") { ProposedHome(selectedMember = omarId, scrolled = 2) }
        // proposed: scrolling only - the members row and chips stay exactly where they are
        shot(activity, "home-new-scroll-only.png") { ProposedHome(selectedMember = null, scrolled = 3) }
    }
}
