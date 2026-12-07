package com.example.myapplication.core.network.api

import com.example.myapplication.data.dto.CursorPagedResponse
import com.example.myapplication.data.dto.NotificationResponse
import com.example.myapplication.data.dto.UnreadCountResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {
    @GET("api/v1/notifications")
    suspend fun getNotifications(
        @Query("cursor") cursor: String? = null,
        @Query("pageSize") pageSize: Int = 20,
        @Query("isRead") isRead: Boolean? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): CursorPagedResponse<NotificationResponse>

    @GET("api/v1/notifications/unread-count")
    suspend fun getUnreadCount(): UnreadCountResponse

    @POST("api/v1/notifications/{id}/read")
    suspend fun markAsRead(@Path("id") id: Int): Response<Unit>

    @POST("api/v1/notifications/read-all")
    suspend fun markAllAsRead(): Response<Unit>
}