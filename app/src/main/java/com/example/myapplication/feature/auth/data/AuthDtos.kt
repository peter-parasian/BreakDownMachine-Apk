package com.example.myapplication.feature.auth.data

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val userName: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val name: String,
    val userName: String,
    val password: String,
    val phone: String,
    val role: String,
    val departmentId: Int? = null,
    val lineId: Int? = null
)

@Serializable
data class PublicDepartmentResponse(
    val id: Int,
    val name: String,
    val createdAt: String = "",
    val updatedAt: String = ""
)

@Serializable
data class PublicLineResponse(
    val id: Int,
    val name: String,
    val departmentId: Int,
    val departmentName: String,
    val createdAt: String = "",
    val updatedAt: String = ""
)

typealias RefreshTokenRequest = com.example.myapplication.core.network.RefreshTokenRequest
typealias AuthResponse = com.example.myapplication.core.network.AuthResponse
typealias UserResponse = com.example.myapplication.core.storage.UserResponse