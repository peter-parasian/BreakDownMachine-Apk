package com.example.myapplication.feature.workflow.data

import kotlinx.serialization.Serializable

@Serializable
data class DamageReportResponse(
    val reportId: Int,
    val machineId: Int,
    val machineName: String,
    val machineStatus: String? = null,
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String,
    val reportedById: Int,
    val reportedByName: String,
    val reportedAt: String,
    val status: Boolean? = null,
    val description: String
)

@Serializable
data class CreateDamageReportRequest(
    val machineId: Int,
    val description: String
)

@Serializable
data class RejectDamageReportRequest(
    val reason: String
)

@Serializable
data class RepairScheduleResponse(
    val scheduleId: Int,
    val reportId: Int,
    val machineId: Int,
    val machineName: String,
    val machineStatus: String? = null,
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String,
    val createdById: Int,
    val createdByName: String,
    val createdAt: String,
    val scheduleDate: String? = null,
    val approvalStatus: Boolean? = null,
    val description: String,
    val hasKytReport: Boolean
)

@Serializable
data class CreateRepairScheduleRequest(
    val reportId: Int,
    val scheduleDate: String,
    val description: String
)

@Serializable
data class RejectRepairScheduleRequest(
    val reason: String
)

@Serializable
data class KytTechnicianResponse(
    val id: Int,
    val name: String,
    val departmentId: Int,
    val departmentName: String
)

@Serializable
data class KytReportResponse(
    val kytId: Int,
    val scheduleId: Int,
    val reportId: Int,
    val machineId: Int,
    val machineName: String,
    val machineStatus: String? = null,
    val departmentId: Int,
    val departmentName: String,
    val createdById: Int,
    val createdByName: String,
    val createdAt: String,
    val approvalStatus: Boolean? = null,
    val dangerousMode: Int,
    val prepareProcess: String,
    val preparePrediction: String,
    val prepareControl: String,
    val mainProcess: String,
    val mainPrediction: String,
    val mainControl: String,
    val confirmProcess: String,
    val confirmPrediction: String,
    val confirmControl: String,
    val analysis: String,
    val description: String,
    val action: String,
    val reviewedById: Int? = null,
    val reviewedByName: String? = null,
    val technicians: List<KytTechnicianResponse> = emptyList()
)

@Serializable
data class CreateKytReportRequest(
    val scheduleId: Int,
    val dangerousMode: Int,
    val prepareProcess: String,
    val preparePrediction: String,
    val prepareControl: String,
    val mainProcess: String,
    val mainPrediction: String,
    val mainControl: String,
    val confirmProcess: String,
    val confirmPrediction: String,
    val confirmControl: String,
    val analysis: String,
    val description: String? = null,
    val action: String,
    val technicianIds: List<Int>
)

@Serializable
data class UpdateKytReportRequest(
    val dangerousMode: Int,
    val prepareProcess: String,
    val preparePrediction: String,
    val prepareControl: String,
    val mainProcess: String,
    val mainPrediction: String,
    val mainControl: String,
    val confirmProcess: String,
    val confirmPrediction: String,
    val confirmControl: String,
    val analysis: String,
    val description: String? = null,
    val action: String,
    val technicianIds: List<Int>
)

@Serializable
data class RejectKytReportRequest(
    val reason: String
)

@Serializable
data class RepairLogResponse(
    val logId: Int,
    val reportId: Int,
    val machineId: Int,
    val machineName: String,
    val machineStatus: String? = null,
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String,
    val kytApprovalTime: String? = null,
    val repairCompletionTime: String? = null,
    val approvalStatus: Boolean? = null
)

// Lookup DTOs (terisolasi dari feature/masterdata)
@Serializable
data class WorkflowMachineAssignment(
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String
)

@Serializable
data class WorkflowMachineResponse(
    val id: Int,
    val name: String,
    val status: String? = null,
    val assignments: List<WorkflowMachineAssignment> = emptyList()
)

// Damage Report Tracking DTOs
@Serializable
data class DamageReportTrackingSummaryResponse(
    val reportId: Int,
    val machineId: Int,
    val machineName: String,
    val machineStatus: String? = null,
    val departmentId: Int,
    val departmentName: String,
    val lineId: Int,
    val lineName: String,
    val reportedById: Int,
    val reportedByName: String,
    val reportedAt: String,
    val description: String,
    val currentStage: String,
    val scheduleDate: String? = null,
    val repairCompletionTime: String? = null,
    val currentStageLabel: String,
    val waitingForRole: String? = null,
    val isClosed: Boolean,
    val stepNumber: Int,
    val totalSteps: Int = 5
)

@Serializable
data class TrackingEventResponse(
    val code: String,
    val title: String,
    val state: String, // "Done" | "Rejected" | "Waiting"
    val occurredAt: String? = null,
    val actorName: String? = null,
    val actorRole: String? = null,
    val notes: String? = null
)

@Serializable
data class DamageReportTrackingDetailResponse(
    val report: DamageReportTrackingSummaryResponse,
    val timeline: List<TrackingEventResponse> = emptyList()
)