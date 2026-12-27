package com.focusgate.app.ui.screens.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.domain.model.ExtensionReason
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.ui.components.ArtThumbBadge
import com.focusgate.app.ui.components.CategoryTag
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.FocusTimerRing
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.artRes
import com.focusgate.app.ui.components.bounceClick
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber
import com.focusgate.app.ui.theme.liquidGlassRimBrush
import com.focusgate.app.ui.theme.screenScaffoldBackground

/**
 * Calm, distraction-free Focus Session sanctuary with breathing FocusTimerRing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSessionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToReview: (sessionId: String, endedEarly: Boolean) -> Unit,
    viewModel: FocusSessionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showExtendDialog by viewModel.showExtendDialog.collectAsStateWithLifecycle()

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.session_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scaffoldBg
                )
            )
        }
    ) { innerPadding ->
        val session = state.session
        val task = state.task

        if (!state.isLoading && (session == null || task == null)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.session_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        if (session == null || task == null) return@Scaffold

        val isPaused = session.status == SessionStatus.PAUSED
        val isExpired = state.clock.isExpired || state.clock.overtimeSeconds > 0L
        val isLiquidGlass = LocalLiquidGlass.current
        val targetRingColor = when {
            isExpired -> WarningAmber
            isPaused -> Color(0xFF64748B)
            else -> MaterialTheme.colorScheme.primary
        }
        val ringColor by animateColorAsState(
            targetValue = targetRingColor,
            animationSpec = tween(420),
            label = "sessionRingColor"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top: Luxury Category-Aware Task & Outcome Anchor Card
            ModernCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtThumbBadge(
                        artRes = task.category.artRes(),
                        glowColor = task.category.indicatorColor(),
                        size = 50.dp,
                        cornerRadius = 16.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryTag(category = task.category)
                            if (state.extensions.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.session_extensions_count, state.extensions.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = task.expectedOutcome.ifBlank { stringResource(R.string.session_no_outcome) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Center: Luxury 60-Tick Holographic Liquid Glass Chronograph
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isExpired) {
                    FlatNoticeBanner(
                        text = stringResource(R.string.session_time_up_banner),
                        accentColor = WarningAmber,
                        icon = Icons.Outlined.WarningAmber
                    )
                }

                FocusTimerRing(
                    progressFraction = state.clock.progressFraction,
                    timeText = if (state.clock.overtimeSeconds > 0L) {
                        "+${Formatters.formatCountdown(state.clock.overtimeSeconds)}"
                    } else {
                        Formatters.formatCountdown(state.clock.remainingSeconds)
                    },
                    statusLabel = when {
                        isPaused -> stringResource(R.string.status_paused)
                        isExpired -> stringResource(R.string.session_overtime_label)
                        else -> stringResource(R.string.session_remaining_label)
                    },
                    ringColor = ringColor,
                    isRunning = !isPaused,
                    size = 296.dp
                )

                // Frosted Glass Telemetry Pill
                Surface(
                    shape = CircleShape,
                    color = if (isLiquidGlass) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surface,
                    border = if (isLiquidGlass) {
                        BorderStroke(1.2.dp, Color.White.copy(alpha = 0.92f))
                    } else {
                        BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = ringColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.session_elapsed_label,
                                    Formatters.formatCountdown(state.clock.activeElapsedSeconds)
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "•",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.session_committed_label,
                                Formatters.formatDurationCompact(state.clock.totalCommittedSeconds)
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bottom: Tactile Liquid Glass Action Deck
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary Glowing Emerald Complete Pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = SuccessGreen.copy(alpha = 0.36f),
                            spotColor = SuccessGreen.copy(alpha = 0.36f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF0284C7))
                            )
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.52f), CircleShape)
                        .bounceClick(scaleDown = 0.97f) {
                            viewModel.finishSession(endedEarly = false, onNavigateToReview = onNavigateToReview)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.session_finish_complete),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Frosted Glass Pause / Resume Pill
                    val pauseTint = if (isPaused) SuccessGreen else MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLiquidGlass) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = 1.2.dp,
                                brush = if (isLiquidGlass) liquidGlassRimBrush(pauseTint) else Brush.linearGradient(
                                    listOf(pauseTint.copy(alpha = 0.45f), pauseTint.copy(alpha = 0.45f))
                                ),
                                shape = CircleShape
                            )
                            .bounceClick(scaleDown = 0.96f, onClick = viewModel::togglePauseResume),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                contentDescription = null,
                                tint = pauseTint,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isPaused) R.string.session_resume else R.string.session_pause
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = pauseTint
                            )
                        }
                    }

                    // Frosted Glass Extend Pill
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLiquidGlass) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = 1.2.dp,
                                brush = if (isLiquidGlass) liquidGlassRimBrush(WarningAmber) else Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant)
                                ),
                                shape = CircleShape
                            )
                            .bounceClick(scaleDown = 0.96f, onClick = viewModel::openExtendDialog),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreTime,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.session_extend_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { viewModel.finishSession(endedEarly = true, onNavigateToReview = onNavigateToReview) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StopCircle,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.session_end_early),
                        color = ErrorRed
                    )
                }
            }
        }
    }

    if (showExtendDialog) {
        ExtendSessionDialog(
            defaultMinutes = state.defaultExtensionMinutes,
            onDismiss = viewModel::dismissExtendDialog,
            onConfirm = { minutes, reason, note ->
                viewModel.extendSession(minutes, reason, note)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtendSessionDialog(
    defaultMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Int, reason: ExtensionReason, note: String) -> Unit
) {
    val presets = listOf(10, 15, 25, 30, 45)
    var selectedMinutes by remember(defaultMinutes) { mutableIntStateOf(defaultMinutes) }
    var customInput by remember(defaultMinutes) {
        mutableStateOf(if (defaultMinutes !in presets) defaultMinutes.toString() else "")
    }
    var isCustom by remember(defaultMinutes) { mutableStateOf(defaultMinutes !in presets) }
    var selectedReason by remember { mutableStateOf(ExtensionReason.OUTCOME_NOT_MET) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.extend_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.extend_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = stringResource(R.string.extend_duration_label),
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { mins ->
                        SelectableOptionChip(
                            label = stringResource(R.string.unit_minutes_plus, mins),
                            selected = !isCustom && selectedMinutes == mins,
                            onClick = {
                                isCustom = false
                                selectedMinutes = mins
                            }
                        )
                    }
                    SelectableOptionChip(
                        label = stringResource(R.string.gate_duration_custom),
                        selected = isCustom,
                        onClick = {
                            isCustom = true
                            customInput = selectedMinutes.toString()
                        }
                    )
                }
                if (isCustom) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(3)
                            customInput = clean
                            clean.toIntOrNull()?.let { selectedMinutes = it.coerceIn(1, 180) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                Text(
                    text = stringResource(R.string.extend_reason_label),
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExtensionReason.entries.forEach { reason ->
                        SelectableOptionChip(
                            label = stringResource(reason.labelRes()),
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.extend_note_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMinutes.coerceIn(1, 180), selectedReason, note) },
                shape = CircleShape
            ) {
                Text(text = stringResource(R.string.action_extend))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
