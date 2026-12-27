package com.focusgate.app.system.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.focusgate.app.MainActivity
import com.focusgate.app.R
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.SessionTimerCalculator
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.system.notification.DeepLinkExtras
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): FocusGateRepository
    fun timerCalculator(): SessionTimerCalculator
}

data class FocusWidgetState(
    val todayFocusGoal: String,
    val activeTaskTitle: String?,
    val activeSessionId: String?,
    val remainingText: String?,
    val isPaused: Boolean
)

class FocusGateWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val repository = entryPoint.repository()
        val calculator = entryPoint.timerCalculator()

        val dateKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val dailyGoal = runCatching { repository.getDailyGoal(dateKey) }.getOrNull()
        val activeSession = runCatching { repository.getActiveSession() }.getOrNull()
        val activeTask = activeSession?.let { runCatching { repository.getTaskById(it.taskId) }.getOrNull() }

        val remainingText = activeSession?.let { session ->
            val snap = calculator.calculateSnapshot(
                startedAtMillis = session.startedAtMillis,
                plannedDurationSeconds = session.plannedDurationSeconds,
                accumulatedPauseMillis = session.accumulatedPauseMillis,
                pausedAtMillis = session.pausedAtMillis,
                endedAtMillis = session.endedAtMillis,
                status = session.status,
                nowMillis = System.currentTimeMillis()
            )
            val mins = (snap.remainingSeconds + 59L) / 60L
            if (snap.isExpired) {
                context.getString(R.string.widget_time_up)
            } else {
                context.getString(R.string.widget_minutes_left, mins)
            }
        }

        val state = FocusWidgetState(
            todayFocusGoal = dailyGoal?.mainFocusGoal?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.widget_no_goal_yet),
            activeTaskTitle = activeTask?.title,
            activeSessionId = activeSession?.id,
            remainingText = remainingText,
            isPaused = activeSession?.status == SessionStatus.PAUSED
        )

        provideContent {
            FocusGateWidgetContent(context = context, state = state)
        }
    }
}

@Composable
private fun FocusGateWidgetContent(
    context: Context,
    state: FocusWidgetState
) {
    val startNewIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_FOCUS_GATE)
    }

    val quickIdeaIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_IDEA_INBOX)
    }

    val openActiveIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(DeepLinkExtras.EXTRA_DESTINATION, DeepLinkExtras.DEST_ACTIVE_SESSION)
        putExtra(DeepLinkExtras.EXTRA_SESSION_ID, state.activeSessionId ?: "")
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFFFFFFFF)))
            .cornerRadius(16.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = context.getString(R.string.widget_today_focus_label),
            style = TextStyle(
                color = ColorProvider(Color(0xFF71717A)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = state.todayFocusGoal,
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(Color(0xFF18181B)),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (state.activeTaskTitle != null && state.activeSessionId != null) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(Color(0xFFEFF6FF)))
                    .cornerRadius(10.dp)
                    .clickable(actionStartActivity(openActiveIntent))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.activeTaskTitle,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF1E3A8A)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = if (state.isPaused) {
                        context.getString(R.string.status_paused)
                    } else {
                        state.remainingText ?: ""
                    },
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF2563EB)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(8.dp))
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(ColorProvider(Color(0xFF2563EB)))
                    .cornerRadius(10.dp)
                    .clickable(actionStartActivity(startNewIntent))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = context.getString(R.string.widget_btn_start_task),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFFFFF)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Row(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFFF4F4F5)))
                    .cornerRadius(10.dp)
                    .clickable(actionStartActivity(quickIdeaIntent))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = context.getString(R.string.widget_btn_quick_idea),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF18181B)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

class FocusGateWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusGateWidget()
}

object FocusGateWidgetUpdater {
    suspend fun updateNow(context: Context) {
        runCatching {
            FocusGateWidget().updateAll(context.applicationContext)
        }
    }

    fun requestUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            updateNow(context)
        }
    }
}
