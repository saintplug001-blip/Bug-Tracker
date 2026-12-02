@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.bugtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bugtracker.data.Issue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val vm: IssueViewModel by viewModels { IssueViewModel.Factory }
    private val prefs by lazy { getSharedPreferences("draft", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            // Fresh start: bring back a draft saved in onPause, then try to sync.
            if (vm.draftTitle.value.isBlank() && vm.draftDescription.value.isBlank()) {
                vm.setDraft(
                    prefs.getString("title", "") ?: "",
                    prefs.getString("description", "") ?: "",
                    prefs.getString("priority", "MEDIUM") ?: "MEDIUM"
                )
            }
            com.example.bugtracker.sync.SyncWorker.enqueue(this)
        }

        setContent {
            MaterialTheme {
                BugTrackerScreen(vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Save the unfinished draft so nothing is lost if the user leaves the app.
        prefs.edit()
            .putString("title", vm.draftTitle.value)
            .putString("description", vm.draftDescription.value)
            .putString("priority", vm.draftPriority.value)
            .apply()
    }
}

@Composable
fun BugTrackerScreen(vm: IssueViewModel) {
    val issues by vm.issues.collectAsStateWithLifecycle()
    val title by vm.draftTitle.collectAsStateWithLifecycle()
    val description by vm.draftDescription.collectAsStateWithLifecycle()
    val priority by vm.draftPriority.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = issues.find { it.localId == editingId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bug Tracker") },
                actions = { TextButton(onClick = { vm.syncNow() }) { Text("Sync") } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = vm::setTitle,
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = vm::setDescription,
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { vm.setPriority(p) },
                                label = { Text(p) }
                            )
                        }
                    }
                    Button(onClick = { vm.submit() }) { Text("Add issue") }
                }
            }
            items(issues, key = { it.localId }) { issue ->
                IssueCard(
                    issue = issue,
                    onCycleStatus = { vm.cycleStatus(issue) },
                    onEdit = { editingId = issue.localId },
                    onDelete = { vm.delete(issue) }
                )
            }
        }
    }

    editing?.let { issue ->
        EditDialog(
            issue = issue,
            onDismiss = { editingId = null },
            onSave = { vm.update(it); editingId = null }
        )
    }
}

@Composable
fun IssueCard(issue: Issue, onCycleStatus: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val date = remember(issue.createdAt) {
        SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(issue.createdAt))
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(issue.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(if (issue.synced) "Synced" else "Pending sync", style = MaterialTheme.typography.labelSmall)
            }
            if (issue.description.isNotBlank()) Text(issue.description)
            Text(
                "Priority: ${issue.priority}  |  Status: ${issue.status}  |  $date",
                style = MaterialTheme.typography.bodySmall
            )
            Row {
                TextButton(onClick = onCycleStatus) { Text("Change status") }
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
fun EditDialog(issue: Issue, onDismiss: () -> Unit, onSave: (Issue) -> Unit) {
    var title by rememberSaveable(issue.localId) { mutableStateOf(issue.title) }
    var description by rememberSaveable(issue.localId) { mutableStateOf(issue.description) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit issue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(issue.copy(title = title.trim(), description = description.trim()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
