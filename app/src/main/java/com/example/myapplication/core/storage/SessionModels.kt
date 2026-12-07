package com.example.myapplication.core.storage

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: Int,
    val name: String,
    val userName: String? = null,
    val avatarUrl: String? = null,
    val phone: String? = null,
    val role: String,
    val isVerified: Boolean,
    val departmentId: Int? = null,
    val departmentName: String? = null,
    val lineId: Int? = null,
    val lineName: String? = null,
    val createdAt: String,
    val updatedAt: String
)