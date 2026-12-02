package com.example.bugtracker

import android.app.Application
import androidx.room.Room
import com.example.bugtracker.data.AppDatabase
import com.example.bugtracker.data.IssueApi
import com.example.bugtracker.data.IssueRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Change this to your server address.
 * 10.0.2.2 is how the Android emulator reaches localhost on your computer.
 * On a real phone use your computer's IP, for example http://192.168.1.20:3000/
 * The trailing slash is required by Retrofit.
 */
const val BASE_URL = "http://10.0.2.2:3000/"

class BugTrackerApp : Application() {

    private val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "bugtracker.db").build()
    }

    private val api: IssueApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IssueApi::class.java)
    }

    val repository: IssueRepository by lazy {
        IssueRepository(database.issueDao(), api, this)
    }
}
