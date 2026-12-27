package com.focusgate.app.ui.screens.ideas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusgate.app.data.local.entity.IdeaInboxEntity
import com.focusgate.app.data.repository.FocusGateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class IdeaInboxViewModel @Inject constructor(
    private val repository: FocusGateRepository
) : ViewModel() {

    val ideas: StateFlow<List<IdeaInboxEntity>> = repository.observeActiveIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveIdea(
        existing: IdeaInboxEntity?,
        title: String,
        description: String,
        url: String,
        reasonOfInterest: String,
        reviewAfterDays: Int?
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        val reviewMillis = reviewAfterDays?.takeIf { it > 0 }?.let { days ->
            now + days * 24L * 60L * 60L * 1000L
        } ?: existing?.reviewAtMillis

        viewModelScope.launch {
            repository.saveIdea(
                IdeaInboxEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    title = trimmed,
                    description = description.trim(),
                    url = url.trim(),
                    reasonOfInterest = reasonOfInterest.trim(),
                    savedAtMillis = existing?.savedAtMillis ?: now,
                    reviewAtMillis = reviewMillis,
                    isArchived = false
                )
            )
        }
    }

    fun archiveIdea(idea: IdeaInboxEntity) {
        viewModelScope.launch {
            repository.saveIdea(idea.copy(isArchived = true))
        }
    }

    fun deleteIdea(idea: IdeaInboxEntity) {
        viewModelScope.launch {
            repository.deleteIdea(idea)
        }
    }
}
