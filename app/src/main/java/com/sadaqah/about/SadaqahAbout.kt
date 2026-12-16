package com.sadaqah.about

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Everything that differs between apps. Leave a link `null` to hide its row.
 */
data class SadaqahAboutConfig(
    val appName: String,
    val appVersion: String,
    val charterUrl: String? = null,
    val privacyPolicyUrl: String? = null,
    val sourceCodeUrl: String? = null,
    val contactEmail: String? = null,
    val contributors: List<String> = emptyList(),
    val showDuaLine: Boolean = true,
)

private const val MARK_ASPECT = 0.684f   // width / height of the mark

private val Commitments = listOf(
    "مجاني بالكامل وللأبد، بلا نسخة مدفوعة ولا ميزات مقفولة.",
    "بلا إعلانات من أي نوع.",
    "بلا اشتراكات أو مشتريات داخلية.",
    "بلا تتبع ولا أدوات تحليلات.",
    "لا بيع ولا مشاركة لبياناتك.",
    "بلا حسابات إجبارية؛ يعمل فور تثبيته.",
    "نعلن داخل التطبيق أي تغيير يمس هذه الالتزامات قبل تطبيقه.",
)

/**
 * The unified "About the initiative" screen. Always right-to-left,
 * always in the Sadaqah brand colours, whatever the host app's theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SadaqahAboutScreen(
    config: SadaqahAboutConfig,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,   // pass the app's own Tajawal to avoid bundling it twice
) {
    val c = rememberSadaqahColors()
    val font = fontFamily ?: rememberTajawal()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier,
            containerColor = c.background,
            topBar = {
                TopAppBar(
                    title = { Text("عن المبادرة", style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 20.sp)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Image(
                                imageVector = SadaqahVectors.BackRtl,
                                contentDescription = "رجوع",
                                colorFilter = ColorFilter.tint(c.onSurface),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.background,
                        titleContentColor = c.onSurface,
                    ),
                )
            },
        ) { inner ->
            AboutContent(config, c, font, inner)
        }
    }
}

@Composable
private fun AboutContent(config: SadaqahAboutConfig, c: SadaqahColors, font: FontFamily, inner: PaddingValues) {
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url -> runCatching { uri.openUri(url) } }
    val mail: (String) -> Unit = { address ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    val body = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 15.sp, lineHeight = 25.sp, color = c.onSurface)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(inner)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(c, font)

        Text(
            "«${config.appName}» أحد تطبيقات مبادرة صدقة التقنية الخيرية. نقدّمه مجاناً صدقةً جارية، " +
                "بلا ربح ولا إعلانات ولا اشتراكات، ولا نطلب منك شيئاً في المقابل.",
            style = body,
        )

        Pillars(c, font)

        CommitmentsCard(c, font)

        val links = buildList<Triple<String, String, () -> Unit>> {
            config.charterUrl?.let { add(Triple("ميثاق المبادرة", "الالتزامات كاملة ومعايير قبول التطبيقات") { openUrl(it) }) }
            config.privacyPolicyUrl?.let { add(Triple("سياسة الخصوصية", "صفحة واحدة بلغة بسيطة") { openUrl(it) }) }
            config.sourceCodeUrl?.let { add(Triple("الكود المصدري", "مفتوح المصدر برخصة GPL-3.0") { openUrl(it) }) }
            config.contactEmail?.let { add(Triple("تواصل معنا", it) { mail(it) }) }
        }
        if (links.isNotEmpty()) {
            Card(c) {
                links.forEachIndexed { i, (title, subtitle, action) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                    LinkRow(title, subtitle, c, font, action)
                }
            }
        }

        if (config.contributors.isNotEmpty()) {
            Card(c) {
                Column(Modifier.padding(16.dp)) {
                    Text("شارك في هذا التطبيق", style = body.copy(fontWeight = FontWeight.Bold), modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(4.dp))
                    Text(config.contributors.joinToString("، "), style = body.copy(color = c.muted, fontSize = 14.sp))
                }
            }
        }

        Footer(config, c, font)
    }
}

@Composable
private fun Header(c: SadaqahColors, font: FontFamily) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(c.headerTop, c.headerBottom)))
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            imageVector = SadaqahVectors.Mark,
            contentDescription = "شعار مبادرة صدقة",
            colorFilter = ColorFilter.tint(Color.White),
            modifier = Modifier.height(84.dp).aspectRatio(MARK_ASPECT),
        )
        Spacer(Modifier.height(14.dp))
        Text("صدقة", style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = Color.White))
        Text(
            "مبادرة صدقة التقنية الخيرية",
            style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = Color.White.copy(alpha = 0.92f)),
        )
        Text(
            "Sadaqah · Tech Charity Initiative",
            style = TextStyle(fontSize = 12.sp, letterSpacing = 0.6.sp, color = Color.White.copy(alpha = 0.72f)),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "تطبيقات مجانية.. صدقة جارية",
            style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SadaqahBrand.Sand),
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun Pillars(c: SadaqahColors, font: FontFamily) {
    val items = listOf(
        Triple(SadaqahVectors.Free, "مجاني للأبد", "لا نسخة مدفوعة ولا ميزات مقفولة."),
        Triple(SadaqahVectors.NoAds, "بلا إعلانات", "ولا اشتراكات ولا مشتريات داخلية."),
        Triple(SadaqahVectors.Safe, "بياناتك على جهازك", "لا تتبع، ولا بيع أو مشاركة لبياناتك."),
        Triple(SadaqahVectors.Ongoing, "صدقة جارية", "كود مفتوح المصدر يبقى نفعه مستمراً."),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (icon, title, text) ->
                    PillarCard(icon, title, text, c, font, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun PillarCard(icon: ImageVector, title: String, text: String, c: SadaqahColors, font: FontFamily, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .padding(16.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(c.accentSoft), contentAlignment = Alignment.Center) {
            Image(icon, contentDescription = null, colorFilter = ColorFilter.tint(c.accent), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.onSurface))
        Spacer(Modifier.height(2.dp))
        Text(text, style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 13.sp, lineHeight = 20.sp, color = c.muted))
    }
}

@Composable
private fun CommitmentsCard(c: SadaqahColors, font: FontFamily) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) -90f else 0f, label = "chevron")
    Card(c) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = if (open) "إخفاء" else "عرض") { open = !open }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "التزاماتنا السبعة",
                style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.onSurface),
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Image(SadaqahVectors.ChevronRtl, null, colorFilter = ColorFilter.tint(c.muted), modifier = Modifier.size(20.dp).rotate(turn))
        }
        AnimatedVisibility(visible = open) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Commitments.forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Image(
                            SadaqahVectors.Check, null,
                            colorFilter = ColorFilter.tint(c.accent),
                            modifier = Modifier.padding(top = 3.dp).size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(line, style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 14.sp, lineHeight = 22.sp, color = c.onSurface))
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String, c: SadaqahColors, font: FontFamily, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.onSurface))
            Text(subtitle, style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 13.sp, color = c.muted))
        }
        Image(SadaqahVectors.ChevronRtl, null, colorFilter = ColorFilter.tint(c.muted), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Footer(config: SadaqahAboutConfig, c: SadaqahColors, font: FontFamily) {
    val small = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 13.sp, lineHeight = 21.sp, color = c.muted, textAlign = TextAlign.Center)
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (config.showDuaLine) {
            Text("إن نفعك هذا التطبيق، فلا تنسَ من عمل عليه ووالديهم من صالح دعائك.", style = small.copy(color = c.onSurface))
            Spacer(Modifier.height(8.dp))
        }
        Text("${config.appName} · الإصدار ${config.appVersion}", style = small)
    }
}

@Composable
private fun Card(c: SadaqahColors, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface),
    ) { content() }
}

/**
 * A one-line entry for the host app's settings or menu screen.
 * Tapping it should navigate to [SadaqahAboutScreen].
 */
@Composable
fun SadaqahBadge(onClick: () -> Unit, modifier: Modifier = Modifier, fontFamily: FontFamily? = null) {
    val c = rememberSadaqahColors()
    val font = fontFamily ?: rememberTajawal()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.accentSoft)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                SadaqahVectors.Mark, contentDescription = null,
                colorFilter = ColorFilter.tint(c.accent),
                modifier = Modifier.height(30.dp).aspectRatio(MARK_ASPECT),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ضمن مبادرة صدقة التقنية الخيرية", style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.onSurface))
                Text("تطبيقات مجانية.. صدقة جارية", style = TextStyle(textDirection = TextDirection.Rtl, fontFamily = font, fontSize = 12.sp, color = c.muted))
            }
            Image(SadaqahVectors.ChevronRtl, null, colorFilter = ColorFilter.tint(c.muted), modifier = Modifier.size(18.dp))
        }
    }
}
