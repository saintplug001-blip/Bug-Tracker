package com.example.bugtracker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.createSavedStateHandle
import com.example.bugtracker.data.Issue
import com.example.bugtracker.data.IssueRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class IssueViewModel(
    private val repo: IssueRepository,
    private val state: SavedStateHandle
) : ViewModel() {

    val issues: StateFlow<List<Issue>> = repo.issues
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // The draft lives in SavedStateHandle, so it survives rotation AND process death.
    val draftTitle: StateFlow<String> = state.getStateFlow("title", "")
    val draftDescription: StateFlow<String> = state.getStateFlow("description", "")
    val draftPriority: StateFlow<String> = state.getStateFlow("priority", "MEDIUM")

    val message = MutableStateFlow<String?>(null)

    fun setDraft(title: String, description: String, priority: String) {
        state["title"] = title
        state["description"] = description
        state["priority"] = priority
    }

    fun setTitle(value: String) { state["title"] = value }
    fun setDescription(value: String) { state["description"] = value }
    fun setPriority(value: String) { state["priority"] = value }

    fun submit() {
        val title = draftTitle.value.trim()
        if (title.isEmpty()) {
            message.value = "Please enter a title"
            return
        }
        viewModelScope.launch {
            repo.create(title, draftDescription.value, draftPriority.value)
            setDraft("", "", "MEDIUM")
            message.value = "Saved. It will sync when you are online."
        }
    }

    fun update(issue: Issue) {
        viewModelScope.launch { repo.update(issue) }
    }

    fun cycleStatus(issue: Issue) {
        val next = when (issue.status) {
            "OPEN" -> "IN_PROGRESS"
            "IN_PROGRESS" -> "CLOSED"
            else -> "OPEN"
        }
        update(issue.copy(status = next))
    }

    fun delete(issue: Issue) {
        viewModelScope.launch { repo.delete(issue) }
    }

    fun syncNow() {
        viewModelScope.launch {
            message.value = try {
                repo.sync()
                "Synced"
            } catch (e: IOException) {
                "No connection. Saved offline, will retry automatically."
            } catch (e: HttpException) {
                "Server error ${e.code()}. Will retry automatically."
            }
        }
    }

    fun clearMessage() { message.value = null }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BugTrackerApp
                IssueViewModel(app.repository, createSavedStateHandle())
            }
        }
    }
}
