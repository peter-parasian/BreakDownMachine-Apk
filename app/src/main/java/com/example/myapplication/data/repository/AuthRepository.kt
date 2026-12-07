package com.example.myapplication.data.repository

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.network.api.AuthApi
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.data.dto.AuthResponse
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.LoginRequest
import com.example.myapplication.data.dto.PagedResponse
import com.example.myapplication.data.dto.RefreshTokenRequest
import com.example.myapplication.data.dto.RegisterRequest
import com.example.myapplication.data.dto.UserResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager
) {
    suspend fun getPublicDepartments(): ApiResult<PagedResponse<DepartmentResponse>> = safeApiCall {
        val all = mutableListOf<DepartmentResponse>()
        var page = 1
        while (page <= 1000) {
            val response = authApi.getPublicDepartments(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        val distinct = all.distinctBy { it.id }
        PagedResponse(
            items = distinct,
            page = 1,
            pageSize = maxOf(1, distinct.size),
            totalItems = distinct.size,
            totalPages = 1
        )
    }

    suspend fun getPublicLines(departmentId: Int? = null): ApiResult<PagedResponse<LineResponse>> = safeApiCall {
        val all = mutableListOf<LineResponse>()
        var page = 1
        while (page <= 1000) {
            val response = authApi.getPublicLines(
                page = page,
                pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                departmentId = departmentId
            )
            all += response.items
            if (page >= response.totalPages || response.items.isEmpty()) break
            page++
        }
        val distinct = all.distinctBy { it.id }
        PagedResponse(
            items = distinct,
            page = 1,
            pageSize = maxOf(1, distinct.size),
            totalItems = distinct.size,
            totalPages = 1
        )
    }

    suspend fun login(userName: String, password: String): ApiResult<AuthResponse> {
        val result = safeApiCall {
            authApi.login(LoginRequest(userName = userName.trim(), password = password))
        }
        if (result is ApiResult.Success) {
            sessionManager.updateSession(result.data)
        }
        return result
    }

    suspend fun register(request: RegisterRequest): ApiResult<UserResponse> = safeApiCall {
        authApi.register(request)
    }

    suspend fun logout() {
        val refreshToken = sessionManager.currentRefreshToken()
        runCatching {
            if (!refreshToken.isNullOrBlank()) {
                authApi.logout(RefreshTokenRequest(refreshToken))
            }
        }
        sessionManager.clearSession()
    }
}