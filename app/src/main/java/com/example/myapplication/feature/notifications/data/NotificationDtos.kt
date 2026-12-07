package com.example.myapplication.feature.notifications.data

import kotlinx.serialization.Serializable

@Serializable
data class NotificationResponse(
    val id: Int,
    val type: String = "",
    val title: String = "",
    val message: String = "",
    val referenceType: String = "",
    val referenceId: Int = 0,
    val isRead: Boolean = false,
    val readAt: String? = null,
    val createdAt: String = ""
)

@Serializable
data class UnreadCountResponse(
    val unreadCount: Int = 0
)