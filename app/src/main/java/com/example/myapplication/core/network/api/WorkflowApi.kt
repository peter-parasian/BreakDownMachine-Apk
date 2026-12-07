package com.example.myapplication.core.network.api

import com.example.myapplication.data.dto.CreateDamageReportRequest
import com.example.myapplication.data.dto.CreateKytReportRequest
import com.example.myapplication.data.dto.CreateRepairScheduleRequest
import com.example.myapplication.data.dto.CursorPagedResponse
import com.example.myapplication.data.dto.DamageReportResponse
import com.example.myapplication.data.dto.KytReportResponse
import com.example.myapplication.data.dto.RejectDamageReportRequest
import com.example.myapplication.data.dto.RejectKytReportRequest
import com.example.myapplication.data.dto.RejectRepairScheduleRequest
import com.example.myapplication.data.dto.RepairLogResponse
import com.example.myapplication.data.dto.RepairScheduleResponse
import com.example.myapplication.data.dto.UpdateKytReportRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface WorkflowApi {
    // Damage Reports
    @GET("api/v1/damage-reports")
    suspend fun getDamageReports(
        @Query("cursor") cursor: String? = null,
        @Query("pageSize") pageSize: Int = 20,
        @Query("machineId") machineId: Int? = null,
        @Query("lineId") lineId: Int? = null,
        @Query("status") status: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): CursorPagedResponse<DamageReportResponse>

    @GET("api/v1/damage-reports/{id}")
    suspend fun getDamageReportById(@Path("id") id: Int): DamageReportResponse

    @POST("api/v1/damage-reports")
    suspend fun createDamageReport(@Body request: CreateDamageReportRequest): DamageReportResponse

    @POST("api/v1/damage-reports/{id}/reject")
    suspend fun rejectDamageReport(
        @Path("id") id: Int,
        @Body request: RejectDamageReportRequest
    ): Response<Unit>

    // Repair Schedules
    @GET("api/v1/repair-schedules")
    suspend fun getRepairSchedules(
        @Query("cursor") cursor: String? = null,
        @Query("pageSize") pageSize: Int = 20,
        @Query("reportId") reportId: Int? = null,
        @Query("machineId") machineId: Int? = null,
        @Query("approvalStatus") approvalStatus: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): CursorPagedResponse<RepairScheduleResponse>

    @GET("api/v1/repair-schedules/{id}")
    suspend fun getRepairScheduleById(@Path("id") id: Int): RepairScheduleResponse

    @POST("api/v1/repair-schedules")
    suspend fun createRepairSchedule(@Body request: CreateRepairScheduleRequest): RepairScheduleResponse

    @POST("api/v1/repair-schedules/{id}/reject")
    suspend fun rejectRepairSchedule(
        @Path("id") id: Int,
        @Body request: RejectRepairScheduleRequest
    ): Response<Unit>

    // KYT Reports
    @GET("api/v1/kyt-reports")
    suspend fun getKytReports(
        @Query("cursor") cursor: String? = null,
        @Query("pageSize") pageSize: Int = 20,
        @Query("scheduleId") scheduleId: Int? = null,
        @Query("reportId") reportId: Int? = null,
        @Query("approvalStatus") approvalStatus: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): CursorPagedResponse<KytReportResponse>

    @GET("api/v1/kyt-reports/{id}")
    suspend fun getKytReportById(@Path("id") id: Int): KytReportResponse

    @POST("api/v1/kyt-reports")
    suspend fun createKytReport(@Body request: CreateKytReportRequest): KytReportResponse

    @PUT("api/v1/kyt-reports/{id}")
    suspend fun updateKytReport(
        @Path("id") id: Int,
        @Body request: UpdateKytReportRequest
    ): Response<Unit>

    @DELETE("api/v1/kyt-reports/{id}")
    suspend fun deleteKytReport(@Path("id") id: Int): Response<Unit>

    @POST("api/v1/kyt-reports/{id}/approve")
    suspend fun approveKytReport(@Path("id") id: Int): Response<Unit>

    @POST("api/v1/kyt-reports/{id}/reject")
    suspend fun rejectKytReport(
        @Path("id") id: Int,
        @Body request: RejectKytReportRequest
    ): Response<Unit>

    // Repair Logs
    @GET("api/v1/repair-logs")
    suspend fun getRepairLogs(
        @Query("cursor") cursor: String? = null,
        @Query("pageSize") pageSize: Int = 20,
        @Query("reportId") reportId: Int? = null,
        @Query("machineId") machineId: Int? = null,
        @Query("isCompleted") isCompleted: Boolean? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): CursorPagedResponse<RepairLogResponse>

    @GET("api/v1/repair-logs/{id}")
    suspend fun getRepairLogById(@Path("id") id: Int): RepairLogResponse

    @POST("api/v1/repair-logs/{id}/complete")
    suspend fun completeRepairLog(@Path("id") id: Int): Response<Unit>

    // Maintenance Exports (hanya untuk ManagerMaintenance)
    @Streaming
    @GET("api/v1/maintenance-exports")
    suspend fun exportMaintenanceExcel(
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null
    ): Response<ResponseBody>
}