package com.example.bugtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object PendingAction {
    const val NONE = "NONE"
    const val CREATE = "CREATE"
    const val UPDATE = "UPDATE"
    const val DELETE = "DELETE"
}

@Entity(tableName = "issues")
data class Issue(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteId: Long? = null,
    val title: String,
    val description: String,
    val priority: String = "MEDIUM",      // LOW, MEDIUM, HIGH
    val status: String = "OPEN",          // OPEN, IN_PROGRESS, CLOSED
    val createdAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val pendingAction: String = PendingAction.CREATE
)
