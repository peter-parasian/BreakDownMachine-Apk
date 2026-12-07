package com.example.myapplication.core.network.api

import com.example.myapplication.data.dto.BreakdownByLineResponse
import com.example.myapplication.data.dto.BreakdownTrendResponse
import com.example.myapplication.data.dto.MachineStatusResponse
import com.example.myapplication.data.dto.RepairDurationResponse
import retrofit2.http.GET
import retrofit2.http.Query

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
}