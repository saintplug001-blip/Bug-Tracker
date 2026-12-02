package com.example.bugtracker.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Issue::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun issueDao(): IssueDao
}
