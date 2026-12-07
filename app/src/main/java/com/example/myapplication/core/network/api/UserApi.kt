package com.example.myapplication.core.network.api

import com.example.myapplication.data.dto.ApproveUserRequest
import com.example.myapplication.data.dto.CreateTechnicianRequest
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UpdateTechnicianRequest
import com.example.myapplication.data.dto.UpdateUserProfileRequest
import com.example.myapplication.data.dto.UserResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface UserApi {
    @GET("api/v1/users")
    suspend fun getUsers(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("role") role: String? = null,
        @Query("isVerified") isVerified: Boolean? = null,
        @Query("departmentId") departmentId: Int? = null,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "createdat",
        @Query("sortDirection") sortDirection: String = "desc"
    ): PagedResponse<UserResponse>

    @GET("api/v1/users/me")
    suspend fun getMe(): UserResponse

    @GET("api/v1/users/{id}")
    suspend fun getUserById(@Path("id") id: Int): UserResponse

    @PUT("api/v1/users/{id}/profile")
    suspend fun updateProfile(
        @Path("id") id: Int,
        @Body request: UpdateUserProfileRequest
    ): Response<Unit>

    @PUT("api/v1/users/{id}/approval")
    suspend fun updateApproval(
        @Path("id") id: Int,
        @Body request: ApproveUserRequest
    ): Response<Unit>

    @DELETE("api/v1/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<Unit>

    // Technicians
    @GET("api/v1/users/technicians")
    suspend fun getTechnicians(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("departmentId") departmentId: Int? = null,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<TechnicianResponse>

    @GET("api/v1/users/technicians/{id}")
    suspend fun getTechnicianById(@Path("id") id: Int): TechnicianResponse

    @POST("api/v1/users/technicians")
    suspend fun createTechnician(@Body request: CreateTechnicianRequest): TechnicianResponse

    @PUT("api/v1/users/technicians/{id}")
    suspend fun updateTechnician(
        @Path("id") id: Int,
        @Body request: UpdateTechnicianRequest
    ): Response<Unit>

    @DELETE("api/v1/users/technicians/{id}")
    suspend fun deleteTechnician(@Path("id") id: Int): Response<Unit>
}