package com.focusgate.app.ui.screens.exercise

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.LiquidProgressBar
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.NanoBananaArtStage
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.StaggeredFadeSlideIn
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.bounceClick
import com.focusgate.app.ui.theme.CatPersonalRecovery
import com.focusgate.app.ui.theme.GlassAuroraMint
import com.focusgate.app.ui.theme.LocalLiquidGlass
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ExerciseEmerald = Color(0xFF059669)
private val ExerciseTeal = Color(0xFF0D9488)
private val ExerciseCyan = Color(0xFF0891B2)
private val QuickReminderPresets = listOf(
    6 to 30,
    17 to 30,
    18 to 30,
    20 to 0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseScreen(
    viewModel: ExerciseViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isLiquidGlass = LocalLiquidGlass.current

    var notifGranted by remember { mutableStateOf(viewModel.hasNotificationPermission()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifGranted = viewModel.hasNotificationPermission()
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted || viewModel.hasNotificationPermission()
    }

    val dateHeader = remember(Locale.getDefault(), state.todayDateKey) {
        Formatters.formatTodayHeader(Locale.getDefault())
    }
    val shortRangeFormatter = remember { DateTimeFormatter.ofPattern("dd/MM") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimal Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateHeader,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.exercise_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (state.totalCompletedAllTime > 0) {
                    Surface(
                        shape = CircleShape,
                        color = ExerciseEmerald.copy(alpha = if (isLiquidGlass) 0.16f else 0.12f),
                        border = if (isLiquidGlass) BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)) else null
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_total_badge, state.totalCompletedAllTime),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ExerciseEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero 1-Tap Today Check-in Card
        item {
            StaggeredFadeSlideIn(delayMillis = 20) {
                val heroShape = RoundedCornerShape(28.dp)
                val heroBrush = if (state.isTodayCompleted) {
                    Brush.linearGradient(listOf(Color(0xFF047857), ExerciseEmerald, Color(0xFF10B981)))
                } else if (isLiquidGlass) {
                    Brush.linearGradient(listOf(ExerciseTeal, ExerciseCyan, Color(0xFF2563EB)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF0E7490)))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isLiquidGlass) 18.dp else 14.dp,
                            shape = heroShape,
                            ambientColor = (if (state.isTodayCompleted) ExerciseEmerald else ExerciseTeal).copy(alpha = 0.30f),
                            spotColor = GlassAuroraMint.copy(alpha = 0.30f)
                        )
                        .clip(heroShape)
                        .background(heroBrush)
                        .border(
                            width = if (isLiquidGlass) 1.5.dp else 0.8.dp,
                            color = Color.White.copy(alpha = if (isLiquidGlass) 0.65f else 0.25f),
                            shape = heroShape
                        )
                ) {
                    if (isLiquidGlass) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val burstProgress = remember { Animatable(1f) }
                                var wasDone by remember { mutableStateOf(state.isTodayCompleted) }
                                LaunchedEffect(state.isTodayCompleted) {
                                    if (state.isTodayCompleted && !wasDone) {
                                        burstProgress.snapTo(0f)
                                        burstProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    wasDone = state.isTodayCompleted
                                }
                                if (burstProgress.value < 0.99f) {
                                    Canvas(modifier = Modifier.size(112.dp)) {
                                        val t = burstProgress.value
                                        val alpha = (1f - t).coerceIn(0f, 1f)
                                        val maxR = this.size.minDimension * 0.52f
                                        for (i in 0 until 12) {
                                            val angle = (i * 30.0) * PI / 180.0
                                            val dist = maxR * (0.28f + 0.72f * t)
                                            val pt = Offset(
                                                center.x + (dist * cos(angle)).toFloat(),
                                                center.y + (dist * sin(angle)).toFloat()
                                            )
                                            val dotColor = if (i % 2 == 0) Color(0xFFFDE047) else Color(0xFF6EE7B7)
                                            drawCircle(
                                                color = dotColor.copy(alpha = alpha),
                                                radius = (4.5f - 2.2f * t).dp.toPx(),
                                                center = pt
                                            )
                                        }
                                    }
                                }
                                AnimatedContent(
                                    targetState = state.isTodayCompleted,
                                    transitionSpec = {
                                        (scaleIn(
                                            initialScale = 0.72f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        ) + fadeIn(tween(240))) togetherWith
                                            (scaleOut(targetScale = 0.8f, animationSpec = tween(160)) + fadeOut(tween(160)))
                                    },
                                    label = "exerciseHeroArt"
                                ) { done ->
                                    NanoBananaArtStage(
                                        artRes = if (done) R.drawable.art_exercise_done else R.drawable.art_exercise_active,
                                        size = 96.dp,
                                        auraColor = if (done) Color(0xFFFDE047) else Color(0xFF67E8F9),
                                        isCircular = done,
                                        showOrbitParticles = true
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (state.isTodayCompleted) {
                                        stringResource(R.string.exercise_today_done_title)
                                    } else {
                                        stringResource(R.string.exercise_today_prompt_title)
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (state.isTodayCompleted) {
                                        stringResource(
                                            R.string.exercise_today_done_subtitle,
                                            state.completedInCurrentWeek,
                                            state.settings.weeklyTargetDays
                                        )
                                    } else {
                                        stringResource(R.string.exercise_today_prompt_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                            }
                        }

                        // 1-Tap Action Pill
                        Surface(
                            shape = CircleShape,
                            color = if (state.isTodayCompleted) {
                                Color.White.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.96f)
                            },
                            border = if (state.isTodayCompleted) {
                                BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(CircleShape)
                                .bounceClick(scaleDown = 0.97f) { viewModel.toggleToday() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (state.isTodayCompleted) {
                                        Icons.AutoMirrored.Outlined.Undo
                                    } else {
                                        Icons.Filled.Check
                                    },
                                    contentDescription = null,
                                    tint = if (state.isTodayCompleted) Color.White else ExerciseEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.isTodayCompleted) {
                                        stringResource(R.string.exercise_undo_today)
                                    } else {
                                        stringResource(R.string.exercise_checkin_cta)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.isTodayCompleted) Color.White else Color(0xFF065F46)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Calendar & Session Counter Card
        item {
            StaggeredFadeSlideIn(delayMillis = 70) {
                val target = state.settings.weeklyTargetDays.coerceAtLeast(1)
                val count = state.completedInViewedWeek
                val goalReached = count >= target
                val progress by animateFloatAsState(
                    targetValue = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                    label = "exerciseWeekProgress"
                )
                val rangeLabel = "${state.weekStartMonday.format(shortRangeFormatter)} – ${state.weekEndSunday.format(shortRangeFormatter)}"
                val weekTitle = when (state.weekOffset) {
                    0 -> stringResource(R.string.exercise_this_week, rangeLabel)
                    -1 -> stringResource(R.string.exercise_last_week, rangeLabel)
                    else -> rangeLabel
                }

                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Week Navigation Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = ExerciseEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.exercise_weekly_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = viewModel::previousWeek,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.exercise_prev_week)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .bounceClick(enabled = state.weekOffset != 0) {
                                            viewModel.goToCurrentWeek()
                                        }
                                ) {
                                    Text(
                                        text = weekTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::nextWeek,
                                    enabled = state.weekOffset < 0,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.exercise_next_week)
                                    )
                                }
                            }
                        }

                        // Big Weekly Session Counter + Mini Crystal Ring + Goal Status Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Mini 3D Glowing Weekly Ring
                                val ringAccent = if (goalReached) ExerciseEmerald else MaterialTheme.colorScheme.primary
                                val ringTrack = MaterialTheme.colorScheme.surfaceVariant
                                Box(
                                    modifier = Modifier.size(56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = 6.5.dp.toPx()
                                        val r = (this.size.minDimension - stroke) / 2f
                                        val tl = Offset(center.x - r, center.y - r)
                                        val sz = Size(r * 2f, r * 2f)
                                        drawCircle(color = ringTrack, radius = r, center = center, style = Stroke(width = stroke))
                                        drawArc(
                                            brush = Brush.linearGradient(listOf(ringAccent, Color(0xFF34D399))),
                                            startAngle = -90f,
                                            sweepAngle = 360f * progress,
                                            useCenter = false,
                                            topLeft = tl,
                                            size = sz,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.5f),
                                            startAngle = -90f,
                                            sweepAngle = 360f * progress,
                                            useCenter = false,
                                            topLeft = tl,
                                            size = sz,
                                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = ringAccent
                                    )
                                }
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 38.sp
                                        ),
                                        color = ringAccent
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.exercise_sessions_of_target, target),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (goalReached) {
                                    SuccessGreen.copy(alpha = 0.14f)
                                } else {
                                    CatPersonalRecovery.copy(alpha = 0.12f)
                                }
                            ) {
                                Text(
                                    text = if (goalReached) {
                                        stringResource(R.string.exercise_goal_reached)
                                    } else {
                                        stringResource(R.string.exercise_sessions_left, (target - count).coerceAtLeast(0))
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (goalReached) SuccessGreen else CatPersonalRecovery,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        LiquidProgressBar(
                            progress = progress,
                            color = if (goalReached) ExerciseEmerald else MaterialTheme.colorScheme.primary,
                            height = 10.dp
                        )

                        // 7-Day Monday -> Sunday Interactive Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            state.weekDays.forEach { cell ->
                                WeekDayBubble(
                                    cell = cell,
                                    onClick = { viewModel.toggleDate(cell.date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.exercise_calendar_tap_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        SubtleDivider()

                        // Simple 1-tap Weekly Target Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.exercise_weekly_target_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (2..7).forEach { days ->
                                    SelectableOptionChip(
                                        label = stringResource(R.string.exercise_target_chip, days),
                                        selected = state.settings.weeklyTargetDays == days,
                                        dotColor = ExerciseEmerald,
                                        onClick = { viewModel.setWeeklyTarget(days) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Simple Daily Exercise Reminder Card
        item {
            StaggeredFadeSlideIn(delayMillis = 120) {
                val s = state.settings
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.exercise_reminder_section_title),
                            leadingIcon = Icons.Outlined.NotificationsActive
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.exercise_reminder_toggle_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.exercise_reminder_toggle_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = s.reminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.setReminderEnabled(enabled)
                                }
                            )
                        }

                        if (s.reminderEnabled && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FlatNoticeBanner(
                                text = stringResource(R.string.settings_notif_permission_missing),
                                accentColor = WarningAmber,
                                icon = Icons.Outlined.WarningAmber,
                                actionLabel = stringResource(R.string.settings_grant_notif),
                                onActionClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = s.reminderEnabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SubtleDivider()

                                // Time Display + Native TimePickerDialog button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.exercise_reminder_time_label),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", s.reminderHour, s.reminderMinute),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, selectedHour, selectedMinute ->
                                                    viewModel.setReminderTime(selectedHour, selectedMinute)
                                                },
                                                s.reminderHour,
                                                s.reminderMinute,
                                                true
                                            ).show()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 46.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.exercise_pick_time))
                                    }
                                }

                                // 1-Tap Quick Time Presets
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickReminderPresets.forEach { (h, m) ->
                                        val selected = s.reminderHour == h && s.reminderMinute == m
                                        SelectableOptionChip(
                                            label = String.format(Locale.US, "%02d:%02d", h, m),
                                            selected = selected,
                                            onClick = { viewModel.setReminderTime(h, m) }
                                        )
                                    }
                                }

                                // Days of Week Selector (T2..CN)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = stringResource(R.string.exercise_reminder_days_label),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        (1..7).forEach { isoDay ->
                                            val active = isoDay in s.reminderDays
                                            val chipBg by animateColorAsState(
                                                targetValue = if (active) {
                                                    ExerciseEmerald
                                                } else if (isLiquidGlass) {
                                                    Color.White.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                animationSpec = tween(180),
                                                label = "remDayBg"
                                            )
                                            val chipText by animateColorAsState(
                                                targetValue = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                animationSpec = tween(180),
                                                label = "remDayTxt"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(chipBg)
                                                    .bounceClick(scaleDown = 0.92f) {
                                                        viewModel.toggleReminderDay(isoDay)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = shortWeekdayLabel(isoDay),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = chipText
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live Next Reminder Status Line
                                state.nextReminderDateTime?.let { next ->
                                    val nextText = formatNextReminderLine(next, state.today, state.isTodayCompleted)
                                    Text(
                                        text = nextText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ExerciseEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun WeekDayBubble(
    cell: ExerciseDayCell,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquidGlass = LocalLiquidGlass.current
    val bubbleBg by animateColorAsState(
        targetValue = when {
            cell.isCompleted -> ExerciseEmerald
            cell.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            isLiquidGlass -> Color.White.copy(alpha = 0.68f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        animationSpec = tween(220),
        label = "dayBubbleBg"
    )
    val borderMod = when {
        cell.isToday && !cell.isCompleted -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
        cell.isToday && cell.isCompleted -> Modifier.border(2.dp, Color(0xFFA7F3D0), CircleShape)
        isLiquidGlass && !cell.isCompleted -> Modifier.border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape)
        else -> Modifier
    }

    Column(
        modifier = modifier
            .alpha(if (cell.isFuture) 0.42f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .bounceClick(enabled = !cell.isFuture, scaleDown = 0.90f, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = shortWeekdayLabel(cell.dayOfWeekIso),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (cell.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        val completedMod = if (cell.isCompleted) {
            Modifier
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = ExerciseEmerald.copy(alpha = 0.40f),
                    spotColor = ExerciseEmerald.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF34D399), ExerciseEmerald, Color(0xFF047857))
                    )
                )
                .border(
                    width = if (cell.isToday) 2.dp else 1.2.dp,
                    color = Color.White.copy(alpha = 0.85f),
                    shape = CircleShape
                )
        } else {
            Modifier
                .clip(CircleShape)
                .background(bubbleBg)
                .then(borderMod)
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .then(completedMod),
            contentAlignment = Alignment.Center
        ) {
            if (cell.isCompleted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.36f), Color.Transparent))
                        )
                )
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = cell.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (cell.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun shortWeekdayLabel(dayOfWeekIso: Int): String = when (dayOfWeekIso) {
    1 -> stringResource(R.string.weekday_short_mon)
    2 -> stringResource(R.string.weekday_short_tue)
    3 -> stringResource(R.string.weekday_short_wed)
    4 -> stringResource(R.string.weekday_short_thu)
    5 -> stringResource(R.string.weekday_short_fri)
    6 -> stringResource(R.string.weekday_short_sat)
    else -> stringResource(R.string.weekday_short_sun)
}

@Composable
private fun formatNextReminderLine(
    next: ZonedDateTime,
    today: LocalDate,
    isTodayCompleted: Boolean
): String {
    val timeText = String.format(Locale.US, "%02d:%02d", next.hour, next.minute)
    val nextDate = next.toLocalDate()
    val dayLabel = when (nextDate) {
        today -> stringResource(R.string.exercise_next_day_today)
        today.plusDays(1) -> stringResource(R.string.exercise_next_day_tomorrow)
        else -> "${shortWeekdayLabel(nextDate.dayOfWeek.value)} (${nextDate.format(DateTimeFormatter.ofPattern("dd/MM"))})"
    }
    return if (isTodayCompleted) {
        stringResource(R.string.exercise_next_reminder_after_done, timeText, dayLabel)
    } else {
        stringResource(R.string.exercise_next_reminder, timeText, dayLabel)
    }
}
