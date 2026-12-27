package com.focusgate.app.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.BuildConfig
import com.focusgate.app.R
import com.focusgate.app.domain.model.AppLanguage
import com.focusgate.app.domain.model.FocusSoundProfile
import com.focusgate.app.domain.model.ThemeMode
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IconBadge
import com.focusgate.app.ui.components.KeyValueRow
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.SingleChoiceChipGroup
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.CatAssetBuilding
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.GlassAuroraCyan
import com.focusgate.app.ui.theme.GlassPrimaryBlue
import com.focusgate.app.ui.theme.WarningAmber
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onOpenProjects: () -> Unit,
    onOpenIdeas: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    var notifGranted by remember { mutableStateOf(viewModel.hasNotificationPermission()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifGranted = viewModel.hasNotificationPermission()
    }
    var showClearConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted || viewModel.hasNotificationPermission()
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = pickedUri?.let {
                runCatching { RingtoneManager.getRingtone(context, it)?.getTitle(context) }.getOrNull()
            }.orEmpty()
            val cur = prefs.reminderSettings
            viewModel.updateReminderSettings(
                cur.copy(
                    soundProfile = FocusSoundProfile.SYSTEM_RINGTONE,
                    customRingtoneUri = pickedUri?.toString(),
                    customRingtoneTitle = title
                )
            )
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonFromUri(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri)
    }

    val dateStamp = remember { Formatters.todayDateKey() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (statusMessage != null) {
            item {
                FlatNoticeBanner(
                    text = statusMessage!!,
                    accentColor = AccentBlue,
                    actionLabel = stringResource(R.string.action_close),
                    onActionClick = viewModel::clearStatusMessage
                )
            }
        }

        // 1. Workspace Links Card
        item {
            SettingsSectionCard {
                SectionHeader(title = stringResource(R.string.settings_section_workspace))
                Spacer(modifier = Modifier.height(4.dp))
                SettingsLinkRow(
                    icon = Icons.Outlined.Folder,
                    iconTint = CatAssetBuilding,
                    title = stringResource(R.string.settings_manage_projects),
                    onClick = onOpenProjects
                )
                SubtleDivider()
                SettingsLinkRow(
                    icon = Icons.Outlined.Lightbulb,
                    iconTint = WarningAmber,
                    title = stringResource(R.string.settings_manage_ideas),
                    onClick = onOpenIdeas
                )
            }
        }

        // 2. Appearance & Language Card
        item {
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_appearance),
                    leadingIcon = Icons.Outlined.Palette
                )
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceChipGroup(
                    options = ThemeMode.entries,
                    selected = prefs.themeMode,
                    labelProvider = {
                        when (it) {
                            ThemeMode.LIQUID_GLASS -> stringResource(R.string.theme_liquid_glass)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            ThemeMode.DARK -> stringResource(R.string.theme_dark)
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        }
                    },
                    iconProvider = {
                        when (it) {
                            ThemeMode.LIQUID_GLASS -> Icons.Outlined.AutoAwesome
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                            ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                        }
                    },
                    dotColorProvider = {
                        when (it) {
                            ThemeMode.LIQUID_GLASS -> GlassPrimaryBlue
                            else -> null
                        }
                    },
                    onSelect = viewModel::setThemeMode
                )

                if (prefs.themeMode == ThemeMode.LIQUID_GLASS) {
                    Text(
                        text = stringResource(R.string.settings_theme_liquid_glass_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = stringResource(R.string.settings_language_label),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceChipGroup(
                    options = AppLanguage.entries,
                    selected = prefs.language,
                    labelProvider = {
                        when (it) {
                            AppLanguage.VIETNAMESE -> stringResource(R.string.language_vi)
                            AppLanguage.ENGLISH -> stringResource(R.string.language_en)
                        }
                    },
                    iconProvider = { Icons.Outlined.Language },
                    onSelect = viewModel::setLanguage
                )
            }
        }

        // 3. Smart Reminders Card
        item {
            val r = prefs.reminderSettings
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_reminders),
                    leadingIcon = Icons.Outlined.NotificationsActive
                )

                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    FlatNoticeBanner(
                        text = stringResource(R.string.settings_notif_permission_missing),
                        accentColor = WarningAmber,
                        icon = Icons.Outlined.WarningAmber,
                        actionLabel = stringResource(R.string.settings_grant_notif),
                        onActionClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_mid_session_title),
                    subtitle = stringResource(R.string.settings_mid_session_desc),
                    checked = r.midSessionEnabled,
                    onCheckedChange = {
                        viewModel.updateReminderSettings(r.copy(midSessionEnabled = it))
                    }
                )

                SubtleDivider()

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_periodic_title),
                    subtitle = stringResource(R.string.settings_periodic_desc),
                    checked = r.periodicEnabled,
                    onCheckedChange = {
                        viewModel.updateReminderSettings(r.copy(periodicEnabled = it))
                    }
                )

                if (r.periodicEnabled) {
                    val unitShortFormat = stringResource(R.string.unit_minutes_short, 0)
                    SliderSettingRow(
                        label = stringResource(R.string.settings_periodic_interval),
                        value = r.periodicIntervalMinutes,
                        valueDisplay = stringResource(R.string.unit_minutes_short, r.periodicIntervalMinutes),
                        formatValue = { mins -> unitShortFormat.replace("0", mins.toString()) },
                        range = 30f..240f,
                        steps = 6,
                        onValueChange = { mins ->
                            viewModel.updateReminderSettings(r.copy(periodicIntervalMinutes = mins))
                        }
                    )
                }

                SubtleDivider()

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_quiet_hours_title),
                    subtitle = stringResource(
                        R.string.settings_quiet_hours_desc,
                        Formatters.formatHourMinute(r.quietStartHour, r.quietStartMinute),
                        Formatters.formatHourMinute(r.quietEndHour, r.quietEndMinute)
                    ),
                    checked = r.quietHoursEnabled,
                    onCheckedChange = {
                        viewModel.updateReminderSettings(r.copy(quietHoursEnabled = it))
                    }
                )

                if (r.quietHoursEnabled) {
                    SliderSettingRow(
                        label = stringResource(R.string.settings_quiet_start),
                        value = r.quietStartHour,
                        valueDisplay = Formatters.formatHourMinute(r.quietStartHour, 0),
                        formatValue = { h -> Formatters.formatHourMinute(h, 0) },
                        range = 0f..23f,
                        steps = 22,
                        onValueChange = { hour ->
                            viewModel.updateReminderSettings(r.copy(quietStartHour = hour, quietStartMinute = 0))
                        }
                    )
                    SliderSettingRow(
                        label = stringResource(R.string.settings_quiet_end),
                        value = r.quietEndHour,
                        valueDisplay = Formatters.formatHourMinute(r.quietEndHour, 0),
                        formatValue = { h -> Formatters.formatHourMinute(h, 0) },
                        range = 0f..23f,
                        steps = 22,
                        onValueChange = { hour ->
                            viewModel.updateReminderSettings(r.copy(quietEndHour = hour, quietEndMinute = 0))
                        }
                    )
                }

                val extUnitTemplate = stringResource(R.string.unit_minutes_short, 0)
                SliderSettingRow(
                    label = stringResource(R.string.settings_default_extension),
                    value = r.defaultExtensionMinutes,
                    valueDisplay = stringResource(R.string.unit_minutes_short, r.defaultExtensionMinutes),
                    formatValue = { mins -> extUnitTemplate.replace("0", mins.toString()) },
                    range = 5f..60f,
                    steps = 10,
                    onValueChange = { mins ->
                        viewModel.updateReminderSettings(r.copy(defaultExtensionMinutes = mins))
                    }
                )

                SubtleDivider()

                // Ringtone, Chime & Haptic Controls
                Text(
                    text = stringResource(R.string.settings_sound_profile_label),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceChipGroup(
                    options = FocusSoundProfile.entries,
                    selected = r.soundProfile,
                    labelProvider = {
                        when (it) {
                            FocusSoundProfile.FOCUS_CHIME -> stringResource(R.string.sound_profile_chime)
                            FocusSoundProfile.ATTENTIVE_BELL -> stringResource(R.string.sound_profile_bell)
                            FocusSoundProfile.SYSTEM_RINGTONE -> stringResource(R.string.sound_profile_system)
                            FocusSoundProfile.SILENT -> stringResource(R.string.sound_profile_silent)
                        }
                    },
                    iconProvider = {
                        when (it) {
                            FocusSoundProfile.FOCUS_CHIME -> Icons.Outlined.MusicNote
                            FocusSoundProfile.ATTENTIVE_BELL -> Icons.Outlined.NotificationsActive
                            FocusSoundProfile.SYSTEM_RINGTONE -> Icons.AutoMirrored.Outlined.VolumeUp
                            FocusSoundProfile.SILENT -> Icons.Outlined.NotificationsOff
                        }
                    },
                    onSelect = { profile ->
                        viewModel.updateReminderSettings(r.copy(soundProfile = profile))
                    }
                )

                if (r.soundProfile == FocusSoundProfile.SYSTEM_RINGTONE) {
                    val currentName = r.customRingtoneTitle.ifBlank {
                        stringResource(R.string.settings_default_system_ringtone)
                    }
                    Text(
                        text = stringResource(R.string.settings_current_ringtone, currentName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val existingUri = r.customRingtoneUri?.let { Uri.parse(it) }
                                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                            }
                            ringtonePickerLauncher.launch(pickerIntent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.settings_pick_ringtone))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::previewNotificationRingtone,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.settings_preview_ringtone), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = viewModel::previewWarningSound,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.settings_preview_warning), maxLines = 1)
                    }
                }

                SubtleDivider()

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_sound_effects_title),
                    subtitle = stringResource(R.string.settings_sound_effects_desc),
                    checked = r.soundEffectsEnabled,
                    onCheckedChange = {
                        viewModel.updateReminderSettings(r.copy(soundEffectsEnabled = it))
                    }
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_haptic_title),
                    subtitle = stringResource(R.string.settings_haptic_desc),
                    checked = r.hapticFeedbackEnabled,
                    onCheckedChange = {
                        viewModel.updateReminderSettings(r.copy(hapticFeedbackEnabled = it))
                    }
                )
            }
        }

        // 4. Decision Engine Weights Card
        item {
            val w = prefs.decisionWeights
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_weights),
                    leadingIcon = Icons.Outlined.Tune,
                    actionLabel = stringResource(R.string.action_reset_defaults),
                    onActionClick = viewModel::resetDecisionWeights
                )
                Text(
                    text = stringResource(R.string.settings_weights_desc, w.total),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SliderSettingRow(
                    label = stringResource(R.string.weight_cash_flow),
                    value = w.cashFlowWeight,
                    valueDisplay = "${w.cashFlowWeight}",
                    range = 0f..60f,
                    steps = 11,
                    onValueChange = { viewModel.updateDecisionWeights(w.copy(cashFlowWeight = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.weight_strategic),
                    value = w.strategicWeight,
                    valueDisplay = "${w.strategicWeight}",
                    range = 0f..60f,
                    steps = 11,
                    onValueChange = { viewModel.updateDecisionWeights(w.copy(strategicWeight = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.weight_bottleneck),
                    value = w.bottleneckWeight,
                    valueDisplay = "${w.bottleneckWeight}",
                    range = 0f..60f,
                    steps = 11,
                    onValueChange = { viewModel.updateDecisionWeights(w.copy(bottleneckWeight = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.weight_asset),
                    value = w.assetBuildingWeight,
                    valueDisplay = "${w.assetBuildingWeight}",
                    range = 0f..60f,
                    steps = 11,
                    onValueChange = { viewModel.updateDecisionWeights(w.copy(assetBuildingWeight = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.weight_necessity),
                    value = w.necessityWeight,
                    valueDisplay = "${w.necessityWeight}",
                    range = 0f..60f,
                    steps = 11,
                    onValueChange = { viewModel.updateDecisionWeights(w.copy(necessityWeight = it)) }
                )
            }
        }

        // 5. Work Time Budget Card
        item {
            val b = prefs.timeBudget
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_budget),
                    leadingIcon = Icons.Outlined.PieChart,
                    actionLabel = stringResource(R.string.action_reset_defaults),
                    onActionClick = viewModel::resetTimeBudget
                )
                Text(
                    text = stringResource(R.string.settings_budget_desc, b.totalPercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SliderSettingRow(
                    label = stringResource(R.string.cat_cash_flow),
                    value = b.cashFlowPercent,
                    valueDisplay = "${b.cashFlowPercent}%",
                    range = 0f..100f,
                    steps = 19,
                    onValueChange = { viewModel.updateTimeBudget(b.copy(cashFlowPercent = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.insights_budget_growth_asset, b.growthAndAssetPercent),
                    value = b.growthAndAssetPercent,
                    valueDisplay = "${b.growthAndAssetPercent}%",
                    range = 0f..100f,
                    steps = 19,
                    onValueChange = { viewModel.updateTimeBudget(b.copy(growthAndAssetPercent = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.cat_exploration),
                    value = b.explorationPercent,
                    valueDisplay = "${b.explorationPercent}%",
                    range = 0f..50f,
                    steps = 9,
                    onValueChange = { viewModel.updateTimeBudget(b.copy(explorationPercent = it)) }
                )
                SliderSettingRow(
                    label = stringResource(R.string.budget_daily_target_minutes),
                    value = b.dailyWorkTargetMinutes,
                    valueDisplay = Formatters.formatDurationCompact(b.dailyWorkTargetMinutes * 60L),
                    range = 120f..720f,
                    steps = 19,
                    onValueChange = { viewModel.updateTimeBudget(b.copy(dailyWorkTargetMinutes = it)) }
                )
            }
        }

        // 6. Data, Backup & Privacy Card
        item {
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_data),
                    leadingIcon = Icons.Outlined.Security
                )
                Text(
                    text = stringResource(R.string.settings_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { exportJsonLauncher.launch("focus_gate_backup_$dateStamp.json") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_export_json))
                }

                OutlinedButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_import_json))
                }

                OutlinedButton(
                    onClick = { exportCsvLauncher.launch("focus_gate_activity_$dateStamp.csv") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_export_csv))
                }

                TextButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_clear_data),
                        color = ErrorRed
                    )
                }
            }
        }

        // 7. App Version & Info Card
        item {
            SettingsSectionCard {
                SectionHeader(
                    title = stringResource(R.string.settings_section_about),
                    leadingIcon = Icons.Outlined.Info
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.art_app_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = GlassAuroraCyan.copy(alpha = 0.28f),
                                spotColor = GlassPrimaryBlue.copy(alpha = 0.28f)
                            )
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SubtleDivider()

                KeyValueRow(
                    label = stringResource(R.string.settings_version_name_label),
                    value = "v${BuildConfig.VERSION_NAME}",
                    valueColor = MaterialTheme.colorScheme.primary
                )
                SubtleDivider()
                KeyValueRow(
                    label = stringResource(R.string.settings_version_code_label),
                    value = "#${BuildConfig.VERSION_CODE}"
                )
                SubtleDivider()
                KeyValueRow(
                    label = stringResource(R.string.settings_build_type_label),
                    value = BuildConfig.BUILD_TYPE.replaceFirstChar { it.uppercase() }
                )
                SubtleDivider()
                KeyValueRow(
                    label = stringResource(R.string.settings_package_label),
                    value = BuildConfig.APPLICATION_ID
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showClearConfirm) {
        val keyword = stringResource(R.string.settings_clear_confirm_keyword)
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(text = stringResource(R.string.settings_clear_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = stringResource(R.string.settings_clear_confirm_body))
                    Text(
                        text = stringResource(R.string.settings_clear_confirm_prompt),
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearConfirm = false
                    },
                    enabled = typed.trim().equals(keyword, ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(content: @Composable () -> Unit) {
    ModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, tint = iconTint, size = 36.dp, iconSize = 18.dp)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    value: Int,
    valueDisplay: String,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Int) -> Unit,
    formatValue: ((Int) -> String)? = null
) {
    var draftValue by remember(value) {
        mutableFloatStateOf(value.toFloat().coerceIn(range.start, range.endInclusive))
    }
    var isDragging by remember { mutableStateOf(false) }

    val displayed = if (isDragging) {
        val rounded = draftValue.roundToInt()
        formatValue?.invoke(rounded) ?: rounded.toString()
    } else {
        valueDisplay
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = displayed,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = draftValue,
            onValueChange = {
                isDragging = true
                draftValue = it
            },
            onValueChangeFinished = {
                isDragging = false
                val committed = draftValue.roundToInt()
                if (committed != value) {
                    onValueChange(committed)
                }
            },
            valueRange = range,
            steps = steps
        )
    }
}
