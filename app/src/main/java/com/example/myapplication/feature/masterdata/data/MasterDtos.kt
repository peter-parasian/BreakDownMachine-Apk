package com.example.myapplication.feature.masterdata.data

import kotlinx.serialization.Serializable

@Serializable
data class DepartmentResponse(
    val id: Int,
    val name: String,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CreateDepartmentRequest(
    val name: String
)

@Serializable
data class UpdateDepartmentRequest(
    val name: String
)

@Serializable
data class LineResponse(
    val id: Int,
    val name: String,
    val departmentId: Int,
    val departmentName: String,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CreateLineRequest(
    val departmentId: Int,
    val name: String
)

@Serializable
data class UpdateLineRequest(
    val departmentId: Int,
    val name: String
)

@Serializable
data class MachineAssignmentResponse(
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String
)

@Serializable
data class MachineAssignmentRequest(
    val departmentId: Int,
    val lineId: Int
)

@Serializable
data class MachineResponse(
    val id: Int,
    val name: String,
    val status: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val assignments: List<MachineAssignmentResponse> = emptyList()
)

@Serializable
data class CreateMachineRequest(
    val name: String,
    val status: String? = null,
    val assignments: List<MachineAssignmentRequest>
)

@Serializable
data class UpdateMachineRequest(
    val name: String,
    val status: String? = null,
    val assignments: List<MachineAssignmentRequest>
)