package com.example.myapplication.feature.dashboard.data

import kotlinx.serialization.Serializable

@Serializable
data class MachineStatusItemResponse(
    val status: String,
    val count: Int
)

@Serializable
data class MachineStatusResponse(
    val asOf: String,
    val total: Int,
    val items: List<MachineStatusItemResponse> = emptyList()
)

@Serializable
data class BreakdownTrendItemResponse(
    val bucketStart: String,
    val count: Int
)

@Serializable
data class BreakdownTrendResponse(
    val from: String,
    val to: String,
    val granularity: String,
    val total: Int,
    val items: List<BreakdownTrendItemResponse> = emptyList()
)

@Serializable
data class BreakdownByLineItemResponse(
    val lineId: Int,
    val lineName: String,
    val departmentName: String,
    val count: Int
)

@Serializable
data class BreakdownByLineResponse(
    val from: String,
    val to: String,
    val top: Int,
    val total: Int,
    val items: List<BreakdownByLineItemResponse> = emptyList()
)

@Serializable
data class RepairDurationItemResponse(
    val machineId: Int,
    val machineName: String,
    val durationHours: Double,
    val repairCount: Int
)

@Serializable
data class RepairDurationResponse(
    val from: String,
    val to: String,
    val top: Int,
    val unit: String = "jam",
    val items: List<RepairDurationItemResponse> = emptyList()
)