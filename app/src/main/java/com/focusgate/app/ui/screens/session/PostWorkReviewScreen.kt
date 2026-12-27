package com.focusgate.app.ui.screens.session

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusgate.app.R
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.ui.components.AnimatedIllustrationStage
import com.focusgate.app.ui.components.Formatters
import com.focusgate.app.ui.components.IconBadge
import com.focusgate.app.ui.components.ModernCard
import com.focusgate.app.ui.components.SelectableOptionChip
import com.focusgate.app.ui.components.SingleChoiceChipGroup
import com.focusgate.app.ui.components.StaggeredFadeSlideIn
import com.focusgate.app.ui.components.icon
import com.focusgate.app.ui.components.labelRes
import com.focusgate.app.ui.theme.SuccessGreen
import com.focusgate.app.ui.theme.screenScaffoldBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkReviewScreen(
    onSaved: () -> Unit,
    viewModel: PostWorkReviewViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val scaffoldBg = screenScaffoldBackground()

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.review_title)) },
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                StaggeredFadeSlideIn {
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AnimatedIllustrationStage(
                                illustrationRes = R.drawable.art_outcome,
                                size = 76.dp,
                                auraColor = SuccessGreen
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = state.task?.title ?: "",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (state.session != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.review_duration_summary,
                                                Formatters.formatDurationCompact(state.session!!.actualActiveSeconds)
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.review_q_outcome),
                        style = MaterialTheme.typography.titleSmall
                    )
                    SingleChoiceChipGroup(
                        options = OutcomeResult.entries,
                        selected = state.outcomeResult,
                        labelProvider = { stringResource(it.labelRes()) },
                        iconProvider = { it.icon() },
                        onSelect = viewModel::selectOutcome
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.review_q_value),
                        style = MaterialTheme.typography.titleSmall
                    )
                    SingleChoiceChipGroup(
                        options = ActualValueType.entries,
                        selected = state.actualValueType,
                        labelProvider = { stringResource(it.labelRes()) },
                        iconProvider = { it.icon() },
                        onSelect = viewModel::selectActualValue
                    )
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconBadge(
                                icon = Icons.Outlined.Payments,
                                tint = SuccessGreen,
                                size = 34.dp,
                                iconSize = 18.dp,
                                cornerRadius = 10.dp
                            )
                            Text(
                                text = stringResource(R.string.review_q_income),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.incomeAmountInput,
                                onValueChange = viewModel::updateIncomeInput,
                                modifier = Modifier.weight(1f),
                                placeholder = { Text(stringResource(R.string.review_income_amount_hint)) },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true
                            )
                            CurrencyCode.entries.forEach { currency ->
                                SelectableOptionChip(
                                    label = currency.name,
                                    selected = state.incomeCurrency == currency,
                                    onClick = { viewModel.selectCurrency(currency) }
                                )
                            }
                        }

                        if (state.incomeAmountInput.isNotBlank()) {
                            SingleChoiceChipGroup(
                                options = IncomeStatus.entries,
                                selected = state.incomeStatus,
                                labelProvider = { stringResource(it.labelRes()) },
                                onSelect = viewModel::selectIncomeStatus
                            )
                            if (state.incomeStatus == IncomeStatus.PROJECTED_UNCONFIRMED) {
                                Text(
                                    text = stringResource(R.string.review_income_projected_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.review_q_note),
                        style = MaterialTheme.typography.titleSmall
                    )
                    ModernCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp
                    ) {
                        OutlinedTextField(
                            value = state.actualOutcomeNote,
                            onValueChange = viewModel::updateActualNote,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.review_note_hint)) },
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.review_q_reflection),
                        style = MaterialTheme.typography.titleSmall
                    )
                    SingleChoiceChipGroup(
                        options = ReflectionChoice.entries,
                        selected = state.reflectionChoice,
                        labelProvider = { stringResource(it.labelRes()) },
                        iconProvider = { it.icon() },
                        onSelect = viewModel::selectReflection
                    )
                }
            }

            item {
                Button(
                    onClick = { viewModel.saveReview(onSaved) },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.review_save_button))
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
