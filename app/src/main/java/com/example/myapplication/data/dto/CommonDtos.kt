package com.example.myapplication.data.dto

import kotlinx.serialization.Serializable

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