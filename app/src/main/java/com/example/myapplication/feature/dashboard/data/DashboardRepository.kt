package com.example.myapplication.feature.dashboard.data

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppError
import com.example.myapplication.core.common.DashboardPeriod
import com.example.myapplication.core.common.ExportFileSaver
import com.example.myapplication.core.common.SavedExportFile
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.network.ApiErrorParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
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
    private val dashboardApi: DashboardApi,
    private val exportFileSaver: ExportFileSaver
) {
    suspend fun loadDashboardBundle(
        period: DashboardPeriod,
        byLineTop: Int = 10,
        repairTechTop: Int = 10,
        repairTotalTop: Int = 10
    ): ApiResult<DashboardBundle> = safeApiCall {
        coroutineScope {
            val statusDeferred = async { dashboardApi.getMachineStatus() }
            val trendDeferred = async { dashboardApi.getBreakdownTrend(period.apiValue) }
            val byLineDeferred = async { dashboardApi.getBreakdownByLine(period.apiValue, byLineTop) }
            val techDeferred = async { dashboardApi.getRepairTechnician(period.apiValue, repairTechTop) }
            val totalDeferred = async { dashboardApi.getRepairTotal(period.apiValue, repairTotalTop) }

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

    suspend fun downloadMaintenanceExcel(
        startDate: String? = null,
        endDate: String? = null
    ): ApiResult<SavedExportFile> = withContext(Dispatchers.IO) {
        try {
            val response = dashboardApi.exportMaintenanceExcel(
                startDate = startDate?.trim()?.takeIf { it.isNotEmpty() },
                endDate = endDate?.trim()?.takeIf { it.isNotEmpty() }
            )
            if (!response.isSuccessful) {
                val raw = response.errorBody()?.string()
                return@withContext ApiResult.Error(ApiErrorParser.parseHttpError(response.code(), raw))
            }
            val body = response.body()
                ?: return@withContext ApiResult.Error(AppError.Unknown("File export kosong dari server."))

            val fallbackName = "Laporan_Maintenance.xlsx"
            val fileName = exportFileSaver.extractFileName(
                response.headers()["Content-Disposition"],
                fallbackName
            )
            val saved = exportFileSaver.saveExportStream(body, fileName)
            ApiResult.Success(saved)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            ApiResult.Error(AppError.Unknown(t.localizedMessage ?: "Gagal mengunduh laporan Excel."))
        }
    }
}