package com.focusgate.app.ui.screens.planning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.ui.components.AnimatedIllustrationStage
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SectionHeader
import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyPlanningScreen(
    onNavigateBack: () -> Unit,
    viewModel: DailyPlanningViewModel = hiltViewModel()
) {
    val state by viewModel.planState.collectAsStateWithLifecycle()

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.planning_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedIllustrationStage(
                            illustrationRes = R.drawable.art_strategy,
                            size = 76.dp
                        )
                        Text(
                            text = stringResource(R.string.planning_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.planning_main_goal_label),
                            leadingIcon = Icons.Outlined.TrackChanges
                        )
                        OutlinedTextField(
                            value = state.mainFocusGoal,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(mainFocusGoal = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_main_goal_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            minLines = 2,
                            maxLines = 3
                        )
                    }
                }
            }

            // Strictly capped at 3 key outcomes
            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.planning_outcomes_label),
                            leadingIcon = Icons.Outlined.Flag
                        )
                        OutlinedTextField(
                            value = state.outcomeOne,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(outcomeOne = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_outcome_1_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = state.outcomeTwo,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(outcomeTwo = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_outcome_2_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = state.outcomeThree,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(outcomeThree = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_outcome_3_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            singleLine = true
                        )
                    }
                }
            }

            item {
                ModernCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.planning_bottleneck_label),
                            leadingIcon = Icons.Outlined.FilterAlt
                        )
                        OutlinedTextField(
                            value = state.bottleneckToSolve,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(bottleneckToSolve = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_bottleneck_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            minLines = 2,
                            maxLines = 3
                        )

                        SectionHeader(
                            title = stringResource(R.string.planning_avoid_label),
                            leadingIcon = Icons.Outlined.Block
                        )
                        OutlinedTextField(
                            value = state.tasksToAvoid,
                            onValueChange = { v -> viewModel.updatePlan { it.copy(tasksToAvoid = v) } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.planning_avoid_hint)) },
                            shape = MaterialTheme.shapes.medium,
                            minLines = 2,
                            maxLines = 3
                        )

                        SectionHeader(
                            title = stringResource(R.string.planning_exploration_limit_label),
                            leadingIcon = Icons.Outlined.Explore
                        )
                        OutlinedTextField(
                            value = state.explorationLimitInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }.take(3)
                                viewModel.updatePlan { it.copy(explorationLimitInput = clean) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.savePlan(onNavigateBack) },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.action_save))
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
