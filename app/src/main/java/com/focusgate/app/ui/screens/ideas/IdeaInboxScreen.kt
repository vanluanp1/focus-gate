package com.focusgate.app.ui.screens.ideas

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import com.focusgate.app.ui.components.FlatNoticeBanner
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IconBadge
import com.focusgate.app.ui.components.IllustratedEmptyState
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SubtleDivider
import com.focusgate.app.ui.theme.AccentBlue
import com.focusgate.app.ui.theme.ErrorRed
import com.focusgate.app.ui.theme.WarningAmber
import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdeaInboxScreen(
    onNavigateBack: () -> Unit,
    onSendToFocusGate: (ideaTitle: String) -> Unit,
    viewModel: IdeaInboxViewModel = hiltViewModel()
) {
    val ideas by viewModel.ideas.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingIdea by remember { mutableStateOf<IdeaInboxEntity?>(null) }

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.ideas_title)) },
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
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.ideas_add))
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
            item {
                FlatNoticeBanner(
                    text = stringResource(R.string.ideas_calm_message),
                    accentColor = AccentBlue,
                    icon = Icons.Outlined.Lightbulb
                )
            }

            if (ideas.isEmpty()) {
                item {
                    IllustratedEmptyState(
                        illustrationRes = R.drawable.art_ideas,
                        message = stringResource(R.string.ideas_empty),
                        actionLabel = stringResource(R.string.ideas_add),
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(ideas, key = { it.id }) { idea ->
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconBadge(
                                    icon = Icons.Outlined.Lightbulb,
                                    tint = WarningAmber,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Text(
                                    text = idea.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (idea.description.isNotBlank()) {
                                Text(
                                    text = idea.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idea.reasonOfInterest.isNotBlank()) {
                                Text(
                                    text = idea.reasonOfInterest,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (idea.url.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Link,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = idea.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            val dates = buildString {
                                append(stringResource(R.string.ideas_saved_on, Formatters.formatDateShort(idea.savedAtMillis)))
                                idea.reviewAtMillis?.let {
                                    append(" • ")
                                    append(stringResource(R.string.ideas_review_on, Formatters.formatDateShort(it)))
                                }
                            }
                            Text(
                                text = dates,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            SubtleDivider()

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                TextButton(
                                    onClick = { onSendToFocusGate(idea.title) },
                                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = stringResource(R.string.ideas_evaluate_now))
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { editingIdea = idea }) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.action_edit),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.archiveIdea(idea) }) {
                                    Icon(
                                        Icons.Outlined.Archive,
                                        contentDescription = stringResource(R.string.ideas_archive),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteIdea(idea) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = ErrorRed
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

    if (showCreateDialog || editingIdea != null) {
        IdeaEditorDialog(
            initial = editingIdea,
            onDismiss = {
                showCreateDialog = false
                editingIdea = null
            },
            onSave = { title, desc, url, reason, reviewDays ->
                viewModel.saveIdea(editingIdea, title, desc, url, reason, reviewDays)
                showCreateDialog = false
                editingIdea = null
            }
        )
    }
}

@Composable
private fun IdeaEditorDialog(
    initial: IdeaInboxEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, url: String, reason: String, reviewDays: Int?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var reason by remember { mutableStateOf(initial?.reasonOfInterest.orEmpty()) }
    var reviewDays by remember { mutableStateOf(if (initial == null) "7" else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (initial == null) R.string.ideas_add else R.string.ideas_edit)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ideas_title_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ideas_desc_label)) },
                    maxLines = 3
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ideas_url_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ideas_reason_label)) },
                    maxLines = 2
                )
                OutlinedTextField(
                    value = reviewDays,
                    onValueChange = { reviewDays = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ideas_review_days_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, desc, url, reason, reviewDays.toIntOrNull()) },
                enabled = title.trim().isNotEmpty()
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
