package com.example.bugtracker.data

import android.content.Context
import com.example.bugtracker.sync.SyncWorker
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

/**
 * Single source of truth. The UI only reads from Room.
 * Every change is saved locally first, then pushed to the server by sync().
 */
class IssueRepository(
    private val dao: IssueDao,
    private val api: IssueApi,
    private val context: Context
) {
    val issues: Flow<List<Issue>> = dao.observeAll()

    suspend fun create(title: String, description: String, priority: String) {
        dao.insert(
            Issue(title = title.trim(), description = description.trim(), priority = priority)
        )
        SyncWorker.enqueue(context)
    }

    suspend fun update(issue: Issue) {
        // A ticket that never reached the server must stay a CREATE.
        val action = if (issue.remoteId == null) PendingAction.CREATE else PendingAction.UPDATE
        dao.update(issue.copy(synced = false, pendingAction = action))
        SyncWorker.enqueue(context)
    }

    suspend fun delete(issue: Issue) {
        if (issue.remoteId == null) {
            dao.delete(issue) // server never knew about it
        } else {
            dao.update(issue.copy(synced = false, pendingAction = PendingAction.DELETE))
        }
        SyncWorker.enqueue(context)
    }

    /** Push local changes first, then pull the latest data from the server. */
    suspend fun sync() {
        dao.getUnsynced().forEach { issue ->
            when (issue.pendingAction) {
                PendingAction.CREATE -> {
                    val saved = api.create(issue.toDto())
                    dao.update(
                        issue.copy(remoteId = saved.id, synced = true, pendingAction = PendingAction.NONE)
                    )
                }
                PendingAction.UPDATE -> {
                    api.update(issue.remoteId!!, issue.toDto())
                    dao.update(issue.copy(synced = true, pendingAction = PendingAction.NONE))
                }
                PendingAction.DELETE -> {
                    try {
                        issue.remoteId?.let { api.delete(it) }
                    } catch (e: HttpException) {
                        if (e.code() != 404) throw e // 404 means it is already gone
                    }
                    dao.delete(issue)
                }
            }
        }

        val remote = api.getIssues()
        remote.forEach { dto ->
            val id = dto.id ?: return@forEach
            val local = dao.findByRemoteId(id)
            when {
                local == null -> dao.insert(dto.toEntity())
                local.synced -> dao.update(dto.toEntity(local.localId))
                // else: a local edit is still waiting to be pushed, so keep it
            }
        }
        dao.deleteMissingFromServer(remote.mapNotNull { it.id })
    }
}
