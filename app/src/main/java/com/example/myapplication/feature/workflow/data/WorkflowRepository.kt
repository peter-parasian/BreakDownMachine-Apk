package com.example.myapplication.feature.workflow.data

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.AppError
import com.example.myapplication.core.common.ExportFileSaver
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.common.SavedExportFile
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.common.safeApiCallUnit
import com.example.myapplication.core.network.ApiErrorParser
import com.example.myapplication.core.network.CursorPagedResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkflowRepository @Inject constructor(
    private val workflowApi: WorkflowApi,
    private val exportFileSaver: ExportFileSaver
) {
    private fun sanitizeSearch(search: String?): String? {
        val trimmed = search?.trim()
        return if (trimmed != null && trimmed.length >= AppConstants.MIN_SEARCH_LENGTH) trimmed else null
    }

    // Lookups
    suspend fun getOperationalMachines(): ApiResult<List<WorkflowMachineResponse>> = safeApiCall {
        val all = mutableListOf<WorkflowMachineResponse>()
        var page = 1
        while (page <= 1000) {
            val response = workflowApi.getMachines(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                status = MachineStatuses.OPERASIONAL
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        all.distinctBy { it.id }
    }

    suspend fun getAllTechnicians(departmentId: Int? = null): ApiResult<List<KytTechnicianResponse>> = safeApiCall {
        val all = mutableListOf<KytTechnicianResponse>()
        var page = 1
        while (page <= 1000) {
            val response = workflowApi.getTechnicians(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                departmentId = departmentId
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        all.distinctBy { it.id }
    }

    // Damage Reports
    suspend fun getDamageReports(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        machineId: Int? = null,
        lineId: Int? = null,
        status: Boolean? = null,
        search: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<DamageReportResponse>> = safeApiCall {
        workflowApi.getDamageReports(
            cursor = cursor,
            pageSize = pageSize,
            machineId = machineId,
            lineId = lineId,
            status = status,
            search = sanitizeSearch(search),
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun createDamageReport(machineId: Int, description: String): ApiResult<DamageReportResponse> =
        safeApiCall {
            workflowApi.createDamageReport(
                CreateDamageReportRequest(machineId = machineId, description = description.trim())
            )
        }

    suspend fun rejectDamageReport(reportId: Int, reason: String): ApiResult<Unit> =
        safeApiCallUnit {
            workflowApi.rejectDamageReport(reportId, RejectDamageReportRequest(reason = reason.trim()))
        }

    // Damage Report Tracking
    suspend fun getDamageReportTracking(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        machineId: Int? = null,
        lineId: Int? = null,
        stage: String? = null,
        isClosed: Boolean? = null,
        search: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<DamageReportTrackingSummaryResponse>> = safeApiCall {
        workflowApi.getDamageReportTracking(
            cursor = cursor,
            pageSize = pageSize,
            machineId = machineId,
            lineId = lineId,
            stage = stage?.takeIf { it.isNotBlank() },
            isClosed = isClosed,
            search = sanitizeSearch(search),
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun getDamageReportTrackingDetail(
        reportId: Int
    ): ApiResult<DamageReportTrackingDetailResponse> = safeApiCall {
        workflowApi.getDamageReportTrackingDetail(reportId)
    }

    // Repair Schedules
    suspend fun getRepairSchedules(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        reportId: Int? = null,
        machineId: Int? = null,
        approvalStatus: Boolean? = null,
        search: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<RepairScheduleResponse>> = safeApiCall {
        workflowApi.getRepairSchedules(
            cursor = cursor,
            pageSize = pageSize,
            reportId = reportId,
            machineId = machineId,
            approvalStatus = approvalStatus,
            search = sanitizeSearch(search),
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun createRepairSchedule(
        reportId: Int,
        scheduleDateIso: String,
        description: String
    ): ApiResult<RepairScheduleResponse> = safeApiCall {
        workflowApi.createRepairSchedule(
            CreateRepairScheduleRequest(
                reportId = reportId,
                scheduleDate = scheduleDateIso,
                description = description.trim()
            )
        )
    }

    suspend fun rejectRepairSchedule(scheduleId: Int, reason: String): ApiResult<Unit> =
        safeApiCallUnit {
            workflowApi.rejectRepairSchedule(scheduleId, RejectRepairScheduleRequest(reason = reason.trim()))
        }

    // KYT Reports
    suspend fun getKytReports(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        scheduleId: Int? = null,
        reportId: Int? = null,
        approvalStatus: Boolean? = null,
        search: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<KytReportResponse>> = safeApiCall {
        workflowApi.getKytReports(
            cursor = cursor,
            pageSize = pageSize,
            scheduleId = scheduleId,
            reportId = reportId,
            approvalStatus = approvalStatus,
            search = sanitizeSearch(search),
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun createKytReport(request: CreateKytReportRequest): ApiResult<KytReportResponse> =
        safeApiCall { workflowApi.createKytReport(request) }

    suspend fun updateKytReport(id: Int, request: UpdateKytReportRequest): ApiResult<Unit> =
        safeApiCallUnit { workflowApi.updateKytReport(id, request) }

    suspend fun deleteKytReport(id: Int): ApiResult<Unit> =
        safeApiCallUnit { workflowApi.deleteKytReport(id) }

    suspend fun approveKytReport(id: Int): ApiResult<Unit> =
        safeApiCallUnit { workflowApi.approveKytReport(id) }

    suspend fun rejectKytReport(id: Int, reason: String): ApiResult<Unit> =
        safeApiCallUnit { workflowApi.rejectKytReport(id, RejectKytReportRequest(reason = reason.trim())) }

    // Repair Logs
    suspend fun getRepairLogs(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        reportId: Int? = null,
        machineId: Int? = null,
        isCompleted: Boolean? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<RepairLogResponse>> = safeApiCall {
        workflowApi.getRepairLogs(
            cursor = cursor,
            pageSize = pageSize,
            reportId = reportId,
            machineId = machineId,
            isCompleted = isCompleted,
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun completeRepairLog(id: Int): ApiResult<Unit> =
        safeApiCallUnit { workflowApi.completeRepairLog(id) }

    // Excel Export (ManagerMaintenance)
    suspend fun downloadMaintenanceExcel(
        startDate: String? = null,
        endDate: String? = null
    ): ApiResult<SavedExportFile> = withContext(Dispatchers.IO) {
        try {
            val response = workflowApi.exportMaintenanceExcel(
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

    suspend fun getAllDamageReports(): ApiResult<List<DamageReportResponse>> = safeApiCall {
        val all = mutableListOf<DamageReportResponse>()
        var cursor: String? = null
        var pages = 0
        while (pages < 5) {
            val res = workflowApi.getDamageReports(cursor = cursor, pageSize = 100)
            all += res.items
            pages++
            if (!res.hasMore || res.nextCursor.isNullOrBlank() || res.items.isEmpty()) break
            cursor = res.nextCursor
        }
        all.distinctBy { it.reportId }
    }

    suspend fun getAllRepairSchedules(): ApiResult<List<RepairScheduleResponse>> = safeApiCall {
        val all = mutableListOf<RepairScheduleResponse>()
        var cursor: String? = null
        var pages = 0
        while (pages < 5) {
            val res = workflowApi.getRepairSchedules(cursor = cursor, pageSize = 100)
            all += res.items
            pages++
            if (!res.hasMore || res.nextCursor.isNullOrBlank() || res.items.isEmpty()) break
            cursor = res.nextCursor
        }
        all.distinctBy { it.scheduleId }
    }

    suspend fun getAllKytReports(): ApiResult<List<KytReportResponse>> = safeApiCall {
        val all = mutableListOf<KytReportResponse>()
        var cursor: String? = null
        var pages = 0
        while (pages < 5) {
            val res = workflowApi.getKytReports(cursor = cursor, pageSize = 100)
            all += res.items
            pages++
            if (!res.hasMore || res.nextCursor.isNullOrBlank() || res.items.isEmpty()) break
            cursor = res.nextCursor
        }
        all.distinctBy { it.kytId }
    }

    suspend fun getAllRepairLogs(isCompleted: Boolean? = null): ApiResult<List<RepairLogResponse>> = safeApiCall {
        val all = mutableListOf<RepairLogResponse>()
        var cursor: String? = null
        var pages = 0
        while (pages < 5) {
            val res = workflowApi.getRepairLogs(
                cursor = cursor,
                pageSize = 100,
                isCompleted = isCompleted
            )
            all += res.items
            pages++
            if (!res.hasMore || res.nextCursor.isNullOrBlank() || res.items.isEmpty()) break
            cursor = res.nextCursor
        }
        all.distinctBy { it.logId }
    }
}