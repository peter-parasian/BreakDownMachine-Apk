package com.example.myapplication.data.repository

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.common.safeApiCallUnit
import com.example.myapplication.core.network.api.MasterApi
import com.example.myapplication.data.dto.CreateDepartmentRequest
import com.example.myapplication.data.dto.CreateLineRequest
import com.example.myapplication.data.dto.CreateMachineRequest
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.MachineAssignmentRequest
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.UpdateDepartmentRequest
import com.example.myapplication.data.dto.UpdateLineRequest
import com.example.myapplication.data.dto.UpdateMachineRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MasterDataRepository @Inject constructor(
    private val masterApi: MasterApi
) {
    private fun sanitizeSearch(search: String?): String? {
        val trimmed = search?.trim()
        return if (trimmed != null && trimmed.length >= AppConstants.MIN_SEARCH_LENGTH) trimmed else null
    }

    // Departments
    suspend fun getDepartments(
        page: Int = 1,
        pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
        search: String? = null
    ): ApiResult<PagedResponse<DepartmentResponse>> = safeApiCall {
        masterApi.getDepartments(page = page, pageSize = pageSize, search = sanitizeSearch(search))
    }

    suspend fun getAllDepartments(): ApiResult<List<DepartmentResponse>> = safeApiCall {
        val all = mutableListOf<DepartmentResponse>()
        var page = 1
        while (page <= 1000) {
            val response = masterApi.getDepartments(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                search = null
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        all.distinctBy { it.id }
    }

    suspend fun createDepartment(name: String): ApiResult<DepartmentResponse> = safeApiCall {
        masterApi.createDepartment(CreateDepartmentRequest(name = name.trim()))
    }

    suspend fun updateDepartment(id: Int, name: String): ApiResult<Unit> = safeApiCallUnit {
        masterApi.updateDepartment(id, UpdateDepartmentRequest(name = name.trim()))
    }

    suspend fun deleteDepartment(id: Int): ApiResult<Unit> = safeApiCallUnit {
        masterApi.deleteDepartment(id)
    }

    // Lines
    suspend fun getLines(
        page: Int = 1,
        pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
        departmentId: Int? = null,
        search: String? = null
    ): ApiResult<PagedResponse<LineResponse>> = safeApiCall {
        masterApi.getLines(
            page = page,
            pageSize = pageSize,
            departmentId = departmentId,
            search = sanitizeSearch(search)
        )
    }

    suspend fun getAllLines(departmentId: Int? = null): ApiResult<List<LineResponse>> = safeApiCall {
        val all = mutableListOf<LineResponse>()
        var page = 1
        while (page <= 1000) {
            val response = masterApi.getLines(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                departmentId = departmentId,
                search = null
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        all.distinctBy { it.id }
    }

    suspend fun createLine(departmentId: Int, name: String): ApiResult<LineResponse> = safeApiCall {
        masterApi.createLine(CreateLineRequest(departmentId = departmentId, name = name.trim()))
    }

    suspend fun updateLine(id: Int, departmentId: Int, name: String): ApiResult<Unit> = safeApiCallUnit {
        masterApi.updateLine(id, UpdateLineRequest(departmentId = departmentId, name = name.trim()))
    }

    suspend fun deleteLine(id: Int): ApiResult<Unit> = safeApiCallUnit {
        masterApi.deleteLine(id)
    }

    // Machines
    suspend fun getMachines(
        page: Int = 1,
        pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
        departmentId: Int? = null,
        lineId: Int? = null,
        status: String? = null,
        search: String? = null
    ): ApiResult<PagedResponse<MachineResponse>> = safeApiCall {
        masterApi.getMachines(
            page = page,
            pageSize = pageSize,
            departmentId = departmentId,
            lineId = lineId,
            status = status,
            search = sanitizeSearch(search)
        )
    }

    suspend fun createMachine(
        name: String,
        status: String?,
        assignments: List<MachineAssignmentRequest>
    ): ApiResult<MachineResponse> = safeApiCall {
        masterApi.createMachine(
            CreateMachineRequest(
                name = name.trim(),
                status = status,
                assignments = assignments
            )
        )
    }

    suspend fun updateMachine(
        id: Int,
        name: String,
        status: String?,
        assignments: List<MachineAssignmentRequest>
    ): ApiResult<Unit> = safeApiCallUnit {
        masterApi.updateMachine(
            id,
            UpdateMachineRequest(
                name = name.trim(),
                status = status,
                assignments = assignments
            )
        )
    }

    suspend fun deleteMachine(id: Int): ApiResult<Unit> = safeApiCallUnit {
        masterApi.deleteMachine(id)
    }
}