package com.example.bugtracker.data

/** Shape of an issue on the server. Kept separate from the Room entity. */
data class IssueDto(
    val id: Long? = null,
    val title: String,
    val description: String,
    val priority: String,
    val status: String,
    val createdAt: Long
)

fun Issue.toDto() = IssueDto(
    id = remoteId,
    title = title,
    description = description,
    priority = priority,
    status = status,
    createdAt = createdAt
)

fun IssueDto.toEntity(localId: Long = 0) = Issue(
    localId = localId,
    remoteId = id,
    title = title,
    description = description,
    priority = priority,
    status = status,
    createdAt = createdAt,
    synced = true,
    pendingAction = PendingAction.NONE
)
