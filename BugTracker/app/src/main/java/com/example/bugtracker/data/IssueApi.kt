package com.example.bugtracker.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface IssueApi {
    @GET("issues")
    suspend fun getIssues(): List<IssueDto>

    @POST("issues")
    suspend fun create(@Body issue: IssueDto): IssueDto

    @PUT("issues/{id}")
    suspend fun update(@Path("id") id: Long, @Body issue: IssueDto): IssueDto

    @DELETE("issues/{id}")
    suspend fun delete(@Path("id") id: Long)
}
