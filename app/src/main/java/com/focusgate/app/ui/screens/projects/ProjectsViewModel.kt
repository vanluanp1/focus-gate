package com.focusgate.app.ui.screens.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.ProjectEntity
import com.focusgate.app.data.repository.FocusGateRepository
import com.focusgate.app.domain.engine.AnalyticsCalculator
import com.focusgate.app.domain.engine.IncomeAnalyticsRecord
import com.focusgate.app.domain.model.IncomeSummary
import com.focusgate.app.domain.model.ProjectStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProjectWithStats(
    val project: ProjectEntity,
    val totalInvestedSeconds: Long,
    val confirmedIncome: IncomeSummary
)

data class ProjectsUiState(
    val items: List<ProjectWithStats> = emptyList(),
    val activeProjectsCount: Int = 0
)

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val repository: FocusGateRepository,
    private val analyticsCalculator: AnalyticsCalculator
) : ViewModel() {

    val uiState: StateFlow<ProjectsUiState> = combine(
        repository.observeAllProjects(),
        repository.observeAllTasks(),
        repository.observeAllIncome()
    ) { projects, tasks, incomes ->
        val items = projects.map { project ->
            val projectTasks = tasks.filter { it.projectId == project.id }
            val totalSeconds = projectTasks.sumOf { it.actualDurationSeconds }
            val projectIncomes = incomes
                .filter { it.projectId == project.id }
                .map { IncomeAnalyticsRecord(it.id, it.projectId, it.amount, it.currency, it.status) }
            ProjectWithStats(
                project = project,
                totalInvestedSeconds = totalSeconds,
                confirmedIncome = analyticsCalculator.summarizeIncome(projectIncomes)
            )
        }
        val activeCount = projects.count {
            it.status == ProjectStatus.ACTIVE || it.status == ProjectStatus.EXPERIMENT
        }
        ProjectsUiState(items = items, activeProjectsCount = activeCount)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProjectsUiState())

    fun saveProject(
        existingId: String?,
        name: String,
        colorHex: Long,
        goal: String,
        role: String,
        priority: Int,
        status: ProjectStatus,
        isStrategicFocus: Boolean,
        dailyLimitMinutes: Int?,
        weeklyLimitMinutes: Int?
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val existing = existingId?.let { repository.getProjectById(it) }
            val entity = ProjectEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = trimmedName,
                colorHex = colorHex,
                goal = goal.trim(),
                role = role.trim(),
                priority = priority.coerceIn(1, 5),
                status = status,
                isStrategicFocus = isStrategicFocus && status != ProjectStatus.ARCHIVED && status != ProjectStatus.PAUSED,
                dailyLimitMinutes = dailyLimitMinutes?.takeIf { it > 0 },
                weeklyLimitMinutes = weeklyLimitMinutes?.takeIf { it > 0 },
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            repository.saveProject(entity)
        }
    }

    fun toggleStrategicFocus(projectId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleStrategicFocus(projectId, enabled)
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
        }
    }

    companion object {
        val COLOR_OPTIONS = listOf(
            0xFF16A34A, // Green
            0xFF2563EB, // Blue
            0xFF7C3AED, // Purple
            0xFFD97706, // Amber
            0xFF475569, // Slate
            0xFFDC2626, // Red
            0xFF0D9488  // Teal
        )
    }
}
