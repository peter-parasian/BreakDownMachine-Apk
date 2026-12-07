package com.example.myapplication.data.repository

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.common.safeApiCallUnit
import com.example.myapplication.core.network.api.UserApi
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.data.dto.ApproveUserRequest
import com.example.myapplication.data.dto.CreateTechnicianRequest
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UpdateTechnicianRequest
import com.example.myapplication.data.dto.UpdateUserProfileRequest
import com.example.myapplication.data.dto.UserResponse
import com.example.myapplication.feature.auth.data.AuthApi
import com.example.myapplication.feature.auth.data.RegisterRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val userApi: UserApi,
    private val authApi: AuthApi,
    private val sessionManager: SessionManager
) {
    private fun sanitizeSearch(search: String?): String? {
        val trimmed = search?.trim()
        return if (trimmed != null && trimmed.length >= AppConstants.MIN_SEARCH_LENGTH) trimmed else null
    }

    suspend fun refreshCurrentUser(): ApiResult<UserResponse> {
        val result = safeApiCall { userApi.getMe() }
        if (result is ApiResult.Success) {
            sessionManager.updateUser(result.data)
        }
        return result
    }

    suspend fun getUsers(
        page: Int = 1,
        pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
        role: String? = null,
        isVerified: Boolean? = null,
        departmentId: Int? = null,
        search: String? = null
    ): ApiResult<PagedResponse<UserResponse>> = safeApiCall {
        userApi.getUsers(
            page = page,
            pageSize = pageSize,
            role = role,
            isVerified = isVerified,
            departmentId = departmentId,
            search = sanitizeSearch(search)
        )
    }

    suspend fun getUnverifiedCount(): ApiResult<Int> = safeApiCall {
        userApi.getUsers(page = 1, pageSize = 1, isVerified = false).totalItems
    }

    suspend fun createUserAccountByAdmin(
        registerRequest: RegisterRequest,
        autoVerify: Boolean
    ): ApiResult<UserResponse> {
        val createResult = safeApiCall { authApi.register(registerRequest) }
        if (createResult is ApiResult.Error) return createResult

        val created = (createResult as ApiResult.Success).data
        if (!autoVerify) return createResult

        val approveResult = safeApiCallUnit {
            userApi.updateApproval(
                created.id,
                ApproveUserRequest(
                    isVerified = true,
                    role = created.role,
                    departmentId = created.departmentId,
                    lineId = created.lineId
                )
            )
        }
        return when (approveResult) {
            is ApiResult.Success -> ApiResult.Success(created.copy(isVerified = true))
            is ApiResult.Error -> approveResult
        }
    }

    suspend fun updateProfile(
        userId: Int,
        name: String,
        phone: String,
        avatarUrl: String? = null
    ): ApiResult<Unit> {
        val result = safeApiCallUnit {
            userApi.updateProfile(
                userId,
                UpdateUserProfileRequest(
                    name = name.trim(),
                    phone = phone.trim(),
                    avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
        if (result is ApiResult.Success && sessionManager.currentUser?.id == userId) {
            refreshCurrentUser()
        }
        return result
    }

    suspend fun updateApproval(
        userId: Int,
        request: ApproveUserRequest
    ): ApiResult<Unit> = safeApiCallUnit {
        userApi.updateApproval(userId, request)
    }

    suspend fun deleteUser(userId: Int): ApiResult<Unit> = safeApiCallUnit {
        userApi.deleteUser(userId)
    }

    // Technicians
    suspend fun getTechnicians(
        page: Int = 1,
        pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
        departmentId: Int? = null,
        search: String? = null
    ): ApiResult<PagedResponse<TechnicianResponse>> = safeApiCall {
        userApi.getTechnicians(
            page = page,
            pageSize = pageSize,
            departmentId = departmentId,
            search = sanitizeSearch(search)
        )
    }

    suspend fun getAllTechnicians(departmentId: Int? = null): ApiResult<List<TechnicianResponse>> = safeApiCall {
        val all = mutableListOf<TechnicianResponse>()
        var page = 1
        while (page <= 1000) {
            val response = userApi.getTechnicians(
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

    suspend fun createTechnician(name: String, departmentId: Int): ApiResult<TechnicianResponse> = safeApiCall {
        userApi.createTechnician(CreateTechnicianRequest(name = name.trim(), departmentId = departmentId))
    }

    suspend fun updateTechnician(id: Int, name: String, departmentId: Int): ApiResult<Unit> = safeApiCallUnit {
        userApi.updateTechnician(id, UpdateTechnicianRequest(name = name.trim(), departmentId = departmentId))
    }

    suspend fun deleteTechnician(id: Int): ApiResult<Unit> = safeApiCallUnit {
        userApi.deleteTechnician(id)
    }
}