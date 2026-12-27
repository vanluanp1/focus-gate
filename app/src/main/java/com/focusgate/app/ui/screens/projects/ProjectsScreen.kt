package com.focusgate.app.ui.screens.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IconBadge
import com.focusgate.app.ui.components.IllustratedEmptyState
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SingleChoiceChipGroup
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.WarningAmber
import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProjectsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteProject by remember { mutableStateOf<ProjectEntity?>(null) }

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.projects_title)) },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.projects_add))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.activeProjectsCount > 3) {
                item {
                    FlatNoticeBanner(
                        text = stringResource(R.string.projects_too_many_active_warning, state.activeProjectsCount),
                        accentColor = WarningAmber,
                        icon = Icons.Outlined.WarningAmber
                    )
                }
            }

            if (state.items.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        illustrationRes = R.drawable.art_asset,
                        message = stringResource(R.string.projects_empty),
                        actionLabel = stringResource(R.string.projects_add),
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(state.items, key = { it.project.id }) { item ->
                    val project = item.project
                    val accent = Color(project.colorHex)

                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        border = if (project.isStrategicFocus) BorderStroke(1.6.dp, accent.copy(alpha = 0.7f)) else null,
                        onClick = { editingProject = project }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconBadge(
                                    icon = Icons.Outlined.Folder,
                                    tint = accent,
                                    size = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = stringResource(project.status.labelRes()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (project.isStrategicFocus) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.projects_strategic_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            if (project.goal.isNotBlank()) {
                                Text(
                                    text = project.goal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val incomeText = Formatters.formatConfirmedIncome(item.confirmedIncome, "")
                            val metaLine = buildString {
                                if (project.role.isNotBlank()) {
                                    append(project.role)
                                    append(" • ")
                                }
                                append(
                                    stringResource(
                                        R.string.projects_stats_format,
                                        Formatters.formatDurationCompact(item.totalInvestedSeconds)
                                    )
                                )
                                if (incomeText.isNotEmpty()) {
                                    append(" • ")
                                    append(incomeText)
                                }
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (incomeText.isNotEmpty()) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            SubtleDivider()

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!project.isStrategicFocus &&
                                    project.status != ProjectStatus.ARCHIVED &&
                                    project.status != ProjectStatus.PAUSED
                                ) {
                                    TextButton(
                                        onClick = { viewModel.toggleStrategicFocus(project.id, true) },
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = stringResource(R.string.projects_set_strategic))
                                    }
                                }
                                TextButton(
                                    onClick = { editingProject = project },
                                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = stringResource(R.string.action_edit))
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                TextButton(
                                    onClick = { pendingDeleteProject = project },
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
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog || editingProject != null) {
        ProjectEditorDialog(
            initial = editingProject,
            onDismiss = {
                showCreateDialog = false
                editingProject = null
            },
            onSave = { name, colorHex, goal, role, priority, status, strategic, dailyLimit, weeklyLimit ->
                viewModel.saveProject(
                    existingId = editingProject?.id,
                    name = name,
                    colorHex = colorHex,
                    goal = goal,
                    role = role,
                    priority = priority,
                    status = status,
                    isStrategicFocus = strategic,
                    dailyLimitMinutes = dailyLimit,
                    weeklyLimitMinutes = weeklyLimit
                )
                showCreateDialog = false
                editingProject = null
            }
        )
    }

    if (pendingDeleteProject != null) {
        val target = pendingDeleteProject!!
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            title = { Text(text = target.name) },
            text = { Text(text = stringResource(R.string.projects_delete_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProject(target)
                        pendingDeleteProject = null
                    }
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProject = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProjectEditorDialog(
    initial: ProjectEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        colorHex: Long,
        goal: String,
        role: String,
        priority: Int,
        status: ProjectStatus,
        isStrategicFocus: Boolean,
        dailyLimit: Int?,
        weeklyLimit: Int?
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var goal by remember { mutableStateOf(initial?.goal.orEmpty()) }
    var role by remember { mutableStateOf(initial?.role.orEmpty()) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: ProjectsViewModel.COLOR_OPTIONS.first()) }
    var priority by remember { mutableIntStateOf(initial?.priority ?: 3) }
    var status by remember { mutableStateOf(initial?.status ?: ProjectStatus.ACTIVE) }
    var strategic by remember { mutableStateOf(initial?.isStrategicFocus ?: false) }
    var dailyLimit by remember { mutableStateOf(initial?.dailyLimitMinutes?.toString().orEmpty()) }
    var weeklyLimit by remember { mutableStateOf(initial?.weeklyLimitMinutes?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.projects_add else R.string.projects_edit
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.projects_name_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.projects_goal_label)) },
                    maxLines = 2
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.projects_role_label)) },
                    singleLine = true
                )

                Text(
                    text = stringResource(R.string.projects_color_label),
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProjectsViewModel.COLOR_OPTIONS.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.projects_status_label),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceChipGroup(
                    options = ProjectStatus.entries,
                    selected = status,
                    labelProvider = { stringResource(it.labelRes()) },
                    onSelect = { status = it }
                )

                Text(
                    text = stringResource(R.string.projects_priority_label),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceChipGroup(
                    options = listOf(1, 2, 3, 4, 5),
                    selected = priority,
                    labelProvider = { "P$it" },
                    onSelect = { priority = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.projects_strategic_badge),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = strategic, onCheckedChange = { strategic = it })
                }

                OutlinedTextField(
                    value = dailyLimit,
                    onValueChange = { dailyLimit = it.filter { c -> c.isDigit() }.take(4) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.projects_daily_limit_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = weeklyLimit,
                    onValueChange = { weeklyLimit = it.filter { c -> c.isDigit() }.take(4) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.projects_weekly_limit_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        colorHex,
                        goal,
                        role,
                        priority,
                        status,
                        strategic,
                        dailyLimit.toIntOrNull(),
                        weeklyLimit.toIntOrNull()
                    )
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
