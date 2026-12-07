package com.example.myapplication.data.repository

import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.safeApiCall
import com.example.myapplication.core.common.safeApiCallUnit
import com.example.myapplication.core.network.api.NotificationApi
import com.example.myapplication.data.dto.CursorPagedResponse
import com.example.myapplication.data.dto.NotificationResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val notificationApi: NotificationApi
) {
    suspend fun getNotifications(
        cursor: String? = null,
        pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
        isRead: Boolean? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): ApiResult<CursorPagedResponse<NotificationResponse>> = safeApiCall {
        notificationApi.getNotifications(
            cursor = cursor,
            pageSize = pageSize,
            isRead = isRead,
            dateFrom = dateFrom,
            dateTo = dateTo
        )
    }

    suspend fun getUnreadCount(): ApiResult<Int> = safeApiCall {
        notificationApi.getUnreadCount().unreadCount
    }

    suspend fun markAsRead(id: Int): ApiResult<Unit> = safeApiCallUnit {
        notificationApi.markAsRead(id)
    }

    suspend fun markAllAsRead(): ApiResult<Unit> = safeApiCallUnit {
        notificationApi.markAllAsRead()
    }
}