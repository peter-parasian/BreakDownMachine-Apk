package com.example.myapplication.core.network

import com.example.myapplication.core.storage.UserResponse
import kotlinx.serialization.Serializable

@Serializable
data class ProblemDetailsDto(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val instance: String? = null,
    val traceId: String? = null,
    val errors: Map<String, List<String>>? = null
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String?
)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresInMinutes: Int = 40,
    val refreshToken: String? = null,
    val user: UserResponse
)

@Serializable
data class PagedResponse<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 10,
    val totalItems: Int = 0,
    val totalPages: Int = 0
)

@Serializable
data class CursorPagedResponse<T>(
    val items: List<T> = emptyList(),
    val pageSize: Int = 10,
    val hasMore: Boolean = false,
    val nextCursor: String? = null
)