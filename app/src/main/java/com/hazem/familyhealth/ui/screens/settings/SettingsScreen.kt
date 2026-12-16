package com.hazem.familyhealth.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.BuildConfig
import com.hazem.familyhealth.R
import com.hazem.familyhealth.ui.theme.TajawalFamily
import com.sadaqah.about.SadaqahBadge
import com.hazem.familyhealth.data.settings.AppFont
import com.hazem.familyhealth.data.settings.AppLanguage
import com.hazem.familyhealth.ui.theme.fontFamily
import androidx.compose.material.icons.outlined.TextFields
import com.hazem.familyhealth.data.settings.SettingsRepository
import com.hazem.familyhealth.data.settings.ThemeMode
import com.hazem.familyhealth.ui.components.AppCard
import com.hazem.familyhealth.ui.appContainer
import com.hazem.familyhealth.ui.backup.statusIcon
import com.hazem.familyhealth.ui.backup.statusTitle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hazem.familyhealth.ui.security.PinMode
import com.hazem.familyhealth.ui.security.SecuritySettingsCard
import com.hazem.familyhealth.ui.components.IconBadge
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    onBack: () -> Unit,
    onPinFlow: (PinMode) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val themeMode by settings.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val font by settings.font.collectAsState(initial = AppFont.TAJAWAL)
    var language by remember { mutableStateOf(settings.currentLanguage()) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            SettingsGroupTitle(stringResource(R.string.settings_appearance))
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SettingLabel(Icons.Outlined.DarkMode, stringResource(R.string.settings_theme))
                    val themeOptions = listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        themeOptions.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { scope.launch { settings.setThemeMode(mode) } },
                                shape = SegmentedButtonDefaults.itemShape(index, themeOptions.size),
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }

                    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    SettingLabel(Icons.Outlined.TextFields, stringResource(R.string.settings_font))
                    val fontOptions = listOf(
                        AppFont.TAJAWAL to R.string.font_tajawal,
                        AppFont.CAIRO to R.string.font_cairo,
                        AppFont.SYSTEM to R.string.font_system,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        fontOptions.forEachIndexed { index, (option, label) ->
                            SegmentedButton(
                                selected = font == option,
                                onClick = { scope.launch { settings.setFont(option) } },
                                shape = SegmentedButtonDefaults.itemShape(index, fontOptions.size),
                            ) {
                                // Each option is written in its own font so the choice is visible
                                Text(stringResource(label), maxLines = 1, fontFamily = option.fontFamily())
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_font_preview),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
                    )

                    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    SettingLabel(Icons.Outlined.Language, stringResource(R.string.settings_language))
                    val languageOptions = listOf(
                        AppLanguage.SYSTEM to R.string.language_system,
                        AppLanguage.ARABIC to R.string.language_arabic,
                        AppLanguage.ENGLISH to R.string.language_english,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        languageOptions.forEachIndexed { index, (lang, label) ->
                            SegmentedButton(
                                selected = language == lang,
                                onClick = {
                                    language = lang
                                    settings.setLanguage(lang) // AppCompat recreates the screen in the new language
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, languageOptions.size),
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }

            SettingsGroupTitle(stringResource(R.string.settings_backup))
            val backup by appContainer().backupSettings.status.collectAsStateWithLifecycle()
            AppCard(Modifier.fillMaxWidth(), onClick = onOpenBackup) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val (icon, tint) = statusIcon(backup.state)
                    IconBadge(icon, tint, size = 40.dp, iconSize = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_backup), style = MaterialTheme.typography.titleSmall)
                        Text(
                            backup.folderName?.let { "${statusTitle(backup.state)} · $it" } ?: stringResource(R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SettingsGroupTitle(stringResource(R.string.settings_security))
            SecuritySettingsCard(onPinFlow = onPinFlow)

            SettingsGroupTitle(stringResource(R.string.settings_about))
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Outlined.Info, MaterialTheme.colorScheme.primary, size = 40.dp, iconSize = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.padding(top = 12.dp))
            SadaqahBadge(onClick = onOpenAbout, fontFamily = TajawalFamily)

            Dedication()
        }
    }
}

/** Closing dedication at the bottom of Settings. */
@Composable
private fun Dedication() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            stringResource(R.string.dedication_line1),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.dedication_line2),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            stringResource(R.string.dedication_line3),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingLabel(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun ComingSoonRow(icon: ImageVector, title: String, subtitle: String) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, MaterialTheme.colorScheme.onSurfaceVariant, size = 40.dp, iconSize = 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(R.string.coming_soon), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
