package com.example.myapplication.data.dto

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

typealias RefreshTokenRequest = com.example.myapplication.core.network.RefreshTokenRequest
typealias AuthResponse = com.example.myapplication.core.network.AuthResponse