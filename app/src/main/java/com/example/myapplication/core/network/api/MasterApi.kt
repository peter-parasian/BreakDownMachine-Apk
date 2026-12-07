package com.example.myapplication.core.network.api

import com.example.myapplication.data.dto.CreateDepartmentRequest
import com.example.myapplication.data.dto.CreateLineRequest
import com.example.myapplication.data.dto.CreateMachineRequest
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.UpdateDepartmentRequest
import com.example.myapplication.data.dto.UpdateLineRequest
import com.example.myapplication.data.dto.UpdateMachineRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MasterApi {
    // Departments
    @GET("api/v1/departments")
    suspend fun getDepartments(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<DepartmentResponse>

    @GET("api/v1/departments/{id}")
    suspend fun getDepartmentById(@Path("id") id: Int): DepartmentResponse

    @POST("api/v1/departments")
    suspend fun createDepartment(@Body request: CreateDepartmentRequest): DepartmentResponse

    @PUT("api/v1/departments/{id}")
    suspend fun updateDepartment(
        @Path("id") id: Int,
        @Body request: UpdateDepartmentRequest
    ): Response<Unit>

    @DELETE("api/v1/departments/{id}")
    suspend fun deleteDepartment(@Path("id") id: Int): Response<Unit>

    // Lines
    @GET("api/v1/lines")
    suspend fun getLines(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("departmentId") departmentId: Int? = null,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<LineResponse>

    @GET("api/v1/lines/{id}")
    suspend fun getLineById(@Path("id") id: Int): LineResponse

    @POST("api/v1/lines")
    suspend fun createLine(@Body request: CreateLineRequest): LineResponse

    @PUT("api/v1/lines/{id}")
    suspend fun updateLine(
        @Path("id") id: Int,
        @Body request: UpdateLineRequest
    ): Response<Unit>

    @DELETE("api/v1/lines/{id}")
    suspend fun deleteLine(@Path("id") id: Int): Response<Unit>

    // Machines
    @GET("api/v1/machines")
    suspend fun getMachines(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("departmentId") departmentId: Int? = null,
        @Query("lineId") lineId: Int? = null,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("sortBy") sortBy: String = "name",
        @Query("sortDirection") sortDirection: String = "asc"
    ): PagedResponse<MachineResponse>

    @GET("api/v1/machines/{id}")
    suspend fun getMachineById(@Path("id") id: Int): MachineResponse

    @POST("api/v1/machines")
    suspend fun createMachine(@Body request: CreateMachineRequest): MachineResponse

    @PUT("api/v1/machines/{id}")
    suspend fun updateMachine(
        @Path("id") id: Int,
        @Body request: UpdateMachineRequest
    ): Response<Unit>

    @DELETE("api/v1/machines/{id}")
    suspend fun deleteMachine(@Path("id") id: Int): Response<Unit>
}