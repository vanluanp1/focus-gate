package com.focusgate.app.ui.screens.activity

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.data.local.entity.TaskEntity
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.ui.components.ArtThumbBadge
import com.focusgate.app.ui.components.CategoryTag
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IllustratedEmptyState
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.artRes
import com.focusgate.app.ui.components.icon
import com.focusgate.app.ui.components.indicatorColor
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber

@Composable
fun ActivityScreen(
    onOpenFocusGate: (prefillTitle: String, prefillProjectId: String?) -> Unit,
    onOpenSession: (sessionId: String) -> Unit,
    viewModel: ActivityViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.activity_title),
                style = MaterialTheme.typography.headlineSmall
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityFilter.entries.forEach { filter ->
                    val (labelRes, icon) = when (filter) {
                        ActivityFilter.ALL -> R.string.activity_filter_all to Icons.AutoMirrored.Outlined.ListAlt
                        ActivityFilter.COMPLETED -> R.string.activity_filter_completed to Icons.Outlined.CheckCircle
                        ActivityFilter.SOMEDAY -> R.string.activity_filter_someday to Icons.Outlined.Schedule
                        ActivityFilter.DELEGATED -> R.string.activity_filter_delegated to Icons.Outlined.SmartToy
                        ActivityFilter.ELIMINATED -> R.string.activity_filter_eliminated to Icons.Outlined.Block
                    }
                    SelectableOptionChip(
                        label = stringResource(labelRes),
                        selected = state.filter == filter,
                        leadingIcon = icon,
                        onClick = { viewModel.setFilter(filter) }
                    )
                }
            }
        }

        if (state.tasks.isEmpty()) {
            IllustratedEmptyState(
                illustrationRes = R.drawable.art_insights,
                message = stringResource(R.string.activity_empty),
                actionLabel = stringResource(R.string.today_start_new_task_cta),
                onAction = { onOpenFocusGate("", null) }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.tasks, key = { it.id }) { task ->
                    ActivityTaskCard(
                        task = task,
                        projectName = task.projectId?.let { state.projectsById[it]?.name },
                        onStartSession = {
                            viewModel.startSessionForTask(
                                taskId = task.id,
                                onStarted = onOpenSession,
                                onConflictActiveSession = onOpenSession
                            )
                        },
                        onReEvaluate = { onOpenFocusGate(task.title, task.projectId) },
                        onMarkCompleted = { viewModel.markTaskStatus(task.id, TaskStatus.COMPLETED) },
                        onDelete = { viewModel.deleteTask(task.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ActivityTaskCard(
    task: TaskEntity,
    projectName: String?,
    onStartSession: () -> Unit,
    onReEvaluate: () -> Unit,
    onMarkCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    ModernCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ArtThumbBadge(
                    artRes = task.category.artRes(),
                    glowColor = task.category.indicatorColor(),
                    size = 46.dp,
                    cornerRadius = 15.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (task.assessmentScore != null) {
                            val scoreTint = when {
                                task.assessmentScore >= 80 -> SuccessGreen
                                task.assessmentScore >= 60 -> AccentBlue
                                task.assessmentScore >= 40 -> WarningAmber
                                else -> ErrorRed
                            }
                            Surface(
                                shape = CircleShape,
                                color = scoreTint.copy(alpha = 0.14f),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.activity_score_badge, task.assessmentScore),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scoreTint,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryTag(category = task.category)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = task.status.icon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(task.status.labelRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val detailParts = buildList {
                if (projectName != null) add(projectName)
                add(Formatters.formatDateTimeShort(task.createdAtMillis))
                if (task.actualDurationSeconds > 0L) {
                    add(Formatters.formatDurationCompact(task.actualDurationSeconds))
                }
                task.reviewResult?.let { add(stringResource(it.labelRes())) }
            }
            Text(
                text = detailParts.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val outcomeDisplay = task.actualOutcome.ifBlank { task.expectedOutcome }
            if (outcomeDisplay.isNotBlank()) {
                Text(
                    text = outcomeDisplay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            SubtleDivider()

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.status == TaskStatus.SOMEDAY || task.status == TaskStatus.DELEGATED) {
                    TextButton(
                        onClick = onStartSession,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.activity_start_someday))
                    }
                    if (task.status == TaskStatus.DELEGATED) {
                        TextButton(
                            onClick = onMarkCompleted,
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(R.string.activity_mark_done))
                        }
                    }
                }
                TextButton(
                    onClick = onReEvaluate,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.activity_re_evaluate))
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
