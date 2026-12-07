package com.example.myapplication.data.repository

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.DashboardPeriod
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.network.api.DashboardApi
import com.example.myapplication.data.dto.BreakdownByLineResponse
import com.example.myapplication.data.dto.BreakdownTrendResponse
import com.example.myapplication.data.dto.MachineStatusResponse
import com.example.myapplication.data.dto.RepairDurationResponse
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardBundle(
    val machineStatus: MachineStatusResponse,
    val breakdownTrend: BreakdownTrendResponse,
    val breakdownByLine: BreakdownByLineResponse,
    val repairTechnician: RepairDurationResponse,
    val repairTotal: RepairDurationResponse
)

@Singleton
class DashboardRepository @Inject constructor(
    private val dashboardApi: DashboardApi
) {
    suspend fun loadDashboardBundle(
        period: DashboardPeriod,
        top: Int = 10
    ): ApiResult<DashboardBundle> = safeApiCall {
        coroutineScope {
            val statusDeferred = async { dashboardApi.getMachineStatus() }
            val trendDeferred = async { dashboardApi.getBreakdownTrend(period.apiValue) }
            val byLineDeferred = async { dashboardApi.getBreakdownByLine(period.apiValue, top) }
            val techDeferred = async { dashboardApi.getRepairTechnician(period.apiValue, top) }
            val totalDeferred = async { dashboardApi.getRepairTotal(period.apiValue, top) }

            DashboardBundle(
                machineStatus = statusDeferred.await(),
                breakdownTrend = trendDeferred.await(),
                breakdownByLine = byLineDeferred.await(),
                repairTechnician = techDeferred.await(),
                repairTotal = totalDeferred.await()
            )
        }
    }

    suspend fun getBreakdownByLine(period: DashboardPeriod, top: Int): ApiResult<BreakdownByLineResponse> =
        safeApiCall { dashboardApi.getBreakdownByLine(period.apiValue, top) }

    suspend fun getRepairTechnician(period: DashboardPeriod, top: Int): ApiResult<RepairDurationResponse> =
        safeApiCall { dashboardApi.getRepairTechnician(period.apiValue, top) }

    suspend fun getRepairTotal(period: DashboardPeriod, top: Int): ApiResult<RepairDurationResponse> =
        safeApiCall { dashboardApi.getRepairTotal(period.apiValue, top) }
}