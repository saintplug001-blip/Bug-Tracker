package com.example.bugtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IssueDao {

    @Query("SELECT * FROM issues WHERE pendingAction != 'DELETE' ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Issue>>

    @Query("SELECT * FROM issues WHERE synced = 0")
    suspend fun getUnsynced(): List<Issue>

    @Query("SELECT * FROM issues WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): Issue?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(issue: Issue): Long

    @Update
    suspend fun update(issue: Issue)

    @Delete
    suspend fun delete(issue: Issue)

    // Removes tickets that were deleted on the server by someone else.
    @Query("DELETE FROM issues WHERE synced = 1 AND remoteId IS NOT NULL AND remoteId NOT IN (:serverIds)")
    suspend fun deleteMissingFromServer(serverIds: List<Long>)
}
