package com.example.myapplication.core.network.api

import com.example.myapplication.core.network.AuthResponse
import com.example.myapplication.core.network.RefreshTokenRequest
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.LoginRequest
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.RegisterRequest
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface AuthRefreshApi {
    @POST("api/v1/auth/refresh")
    fun refreshTokenBlocking(@Body request: RefreshTokenRequest): Call<AuthResponse>
}

interface AuthApi {
    @GET("api/v1/auth/departments")
    suspend fun getPublicDepartments(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<DepartmentResponse>

    @GET("api/v1/auth/lines")
    suspend fun getPublicLines(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("departmentId") departmentId: Int? = null,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<LineResponse>

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): UserResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): AuthResponse

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequest): Response<Unit>
}