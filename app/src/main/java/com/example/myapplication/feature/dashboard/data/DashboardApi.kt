package com.example.myapplication.feature.dashboard.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming

interface DashboardApi {
    @GET("api/v1/dashboard/machine-status")
    suspend fun getMachineStatus(): MachineStatusResponse

    @GET("api/v1/dashboard/breakdown-trend")
    suspend fun getBreakdownTrend(
        @Query("period") period: String
    ): BreakdownTrendResponse

    @GET("api/v1/dashboard/breakdown-by-line")
    suspend fun getBreakdownByLine(
        @Query("period") period: String,
        @Query("top") top: Int? = null
    ): BreakdownByLineResponse

    @GET("api/v1/dashboard/repair-technician")
    suspend fun getRepairTechnician(
        @Query("period") period: String,
        @Query("top") top: Int? = null
    ): RepairDurationResponse

    @GET("api/v1/dashboard/repair-total")
    suspend fun getRepairTotal(
        @Query("period") period: String,
        @Query("top") top: Int? = null
    ): RepairDurationResponse

    @Streaming
    @GET("api/v1/maintenance-exports")
    suspend fun exportMaintenanceExcel(
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null
    ): Response<ResponseBody>
}