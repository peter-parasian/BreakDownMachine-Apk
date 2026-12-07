package com.example.myapplication.feature.users.data

import kotlinx.serialization.Serializable

typealias UserResponse = com.example.myapplication.core.storage.UserResponse

@Serializable
data class UpdateUserProfileRequest(
    val name: String,
    val phone: String,
    val avatarUrl: String? = null
)

@Serializable
data class ApproveUserRequest(
    val isVerified: Boolean,
    val role: String? = null,
    val departmentId: Int? = null,
    val lineId: Int? = null
)

@Serializable
data class CreateUserAccountRequest(
    val name: String,
    val userName: String,
    val password: String,
    val phone: String,
    val role: String,
    val departmentId: Int? = null,
    val lineId: Int? = null
)

@Serializable
data class TechnicianResponse(
    val id: Int,
    val name: String,
    val role: String,
    val departmentId: Int,
    val departmentName: String,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CreateTechnicianRequest(
    val name: String,
    val departmentId: Int
)

@Serializable
data class UpdateTechnicianRequest(
    val name: String,
    val departmentId: Int
)

@Serializable
data class UserDepartmentOption(
    val id: Int,
    val name: String
)

@Serializable
data class UserLineOption(
    val id: Int,
    val name: String,
    val departmentId: Int,
    val departmentName: String = ""
)