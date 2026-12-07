package com.example.myapplication.feature.users.data

import com.example.myapplication.core.network.PagedResponse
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

    @POST("api/v1/auth/register")
    suspend fun registerUser(@Body request: CreateUserAccountRequest): UserResponse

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

    // Dropdown master data (terisolasi dari feature/masterdata)
    @GET("api/v1/departments")
    suspend fun getDepartments(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<UserDepartmentOption>

    @GET("api/v1/lines")
    suspend fun getLines(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("departmentId") departmentId: Int? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<UserLineOption>
}