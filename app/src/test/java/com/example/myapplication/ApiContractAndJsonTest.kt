package com.example.myapplication

import com.example.myapplication.core.common.AppError
import com.example.myapplication.core.network.ApiErrorParser
import com.example.myapplication.core.network.AuthResponse
import com.example.myapplication.core.network.CursorPagedResponse
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.data.KytReportResponse
import com.example.myapplication.feature.workflow.data.RepairLogResponse
import com.example.myapplication.feature.workflow.data.RepairScheduleResponse
import com.example.myapplication.feature.dashboard.data.BreakdownTrendResponse
import com.example.myapplication.feature.dashboard.data.MachineStatusResponse
import com.example.myapplication.feature.notifications.data.NotificationResponse
import com.example.myapplication.feature.notifications.data.UnreadCountResponse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiContractAndJsonTest {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Test
    fun `authResponse deserializes dotnet camelCase contract`() {
        val raw = """
            {
              "accessToken": "jwt.access.token",
              "tokenType": "Bearer",
              "expiresInMinutes": 40,
              "refreshToken": "raw-refresh-token",
              "user": {
                "id": 3,
                "name": "Andi Leader Produksi Pompa",
                "userName": "lp.pompa",
                "avatarUrl": null,
                "phone": "081200000011",
                "role": "LeaderProduction",
                "isVerified": true,
                "departmentId": 1,
                "departmentName": "Departemen Pompa",
                "lineId": 1,
                "lineName": "Lini Pompa 1",
                "createdAt": "2026-12-01T01:00:00Z",
                "updatedAt": "2026-12-01T01:00:00Z"
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<AuthResponse>(raw)
        assertEquals("jwt.access.token", parsed.accessToken)
        assertEquals("raw-refresh-token", parsed.refreshToken)
        assertEquals("LeaderProduction", parsed.user.role)
        assertEquals(1, parsed.user.lineId)
        assertNull(parsed.user.avatarUrl)
    }

    @Test
    fun `dashboard responses deserialize string enums and metrics accurately`() {
        val statusRaw = """
            {
              "asOf": "2026-12-01T14:30:00+07:00",
              "total": 8,
              "items": [
                {"status": "Rusak", "count": 1},
                {"status": "Operasional", "count": 4}
              ]
            }
        """.trimIndent()
        val trendRaw = """
            {
              "from": "2026-12-01T00:00:00+07:00",
              "to": "2026-12-01T14:30:00+07:00",
              "granularity": "Hour",
              "total": 2,
              "items": [
                {"bucketStart": "2026-12-01T08:00:00+07:00", "count": 2}
              ]
            }
        """.trimIndent()

        val status = json.decodeFromString<MachineStatusResponse>(statusRaw)
        val trend = json.decodeFromString<BreakdownTrendResponse>(trendRaw)
        assertEquals(8, status.total)
        assertEquals("Hour", trend.granularity)
        assertEquals(2, trend.items.first().count)
    }

    @Test
    fun `cursorPaged workflow dtos deserialize all nullable and nested fields`() {
        val damageRaw = """
            {
              "items": [{
                "reportId": 10,
                "machineId": 5,
                "machineName": "Injection Molding Pompa C1",
                "machineStatus": "Rusak",
                "departmentId": 1,
                "departmentName": "Departemen Pompa",
                "lineId": 1,
                "lineName": "Lini Pompa 1",
                "reportedById": 3,
                "reportedByName": "Andi",
                "reportedAt": "2026-12-01T01:30:00",
                "status": null,
                "description": "Heater error"
              }],
              "pageSize": 20,
              "hasMore": true,
              "nextCursor": "AQAA"
            }
        """.trimIndent()
        val scheduleRaw = """
            {
              "scheduleId": 4,
              "reportId": 10,
              "machineId": 5,
              "machineName": "Injection Molding Pompa C1",
              "machineStatus": "Pending",
              "departmentId": 1,
              "departmentName": "Departemen Pompa",
              "lineId": 1,
              "lineName": "Lini Pompa 1",
              "createdById": 4,
              "createdByName": "Budi",
              "createdAt": "2026-12-01T02:00:00Z",
              "scheduleDate": "2026-12-01T06:00:00",
              "approvalStatus": null,
              "description": "Ganti heater",
              "hasKytReport": false
            }
        """.trimIndent()
        val kytRaw = """
            {
              "kytId": 7,
              "scheduleId": 4,
              "reportId": 10,
              "machineId": 5,
              "machineName": "Injection Molding Pompa C1",
              "machineStatus": "Pemeriksaan",
              "departmentId": 1,
              "departmentName": "Departemen Pompa",
              "createdById": 5,
              "createdByName": "Citra",
              "createdAt": "2026-12-01T03:00:00Z",
              "approvalStatus": null,
              "dangerousMode": 6,
              "prepareProcess": "LOTO",
              "preparePrediction": "Arus sisa",
              "prepareControl": "Cek multimeter",
              "mainProcess": "Ganti heater",
              "mainPrediction": "Panas",
              "mainControl": "Sarung tangan",
              "confirmProcess": "Uji coba",
              "confirmPrediction": "Korslet",
              "confirmControl": "Cek isolasi",
              "analysis": "Elemen putus",
              "description": "",
              "action": "Ganti elemen",
              "reviewedById": null,
              "reviewedByName": null,
              "technicians": [{"id": 11, "name": "Teknisi Pompa 1", "departmentId": 1, "departmentName": "Departemen Pompa"}]
            }
        """.trimIndent()
        val logRaw = """
            {
              "logId": 9,
              "reportId": 10,
              "machineId": 5,
              "machineName": "Injection Molding Pompa C1",
              "machineStatus": "Perbaikan",
              "departmentId": 1,
              "departmentName": "Departemen Pompa",
              "lineId": 1,
              "lineName": "Lini Pompa 1",
              "kytApprovalTime": "2026-12-01T04:00:00Z",
              "repairCompletionTime": null,
              "approvalStatus": true
            }
        """.trimIndent()

        val drPage = json.decodeFromString<CursorPagedResponse<DamageReportResponse>>(damageRaw)
        val sched = json.decodeFromString<RepairScheduleResponse>(scheduleRaw)
        val kyt = json.decodeFromString<KytReportResponse>(kytRaw)
        val log = json.decodeFromString<RepairLogResponse>(logRaw)

        assertTrue(drPage.hasMore)
        assertEquals("AQAA", drPage.nextCursor)
        assertEquals(false, sched.hasKytReport)
        assertEquals(6, kyt.dangerousMode)
        assertEquals(1, kyt.technicians.size)
        assertNull(log.repairCompletionTime)
    }

    @Test
    fun `notification responses match dotnet notifications controller contract`() {
        val pagedNotificationsRaw = """
            {
              "items": [
                {
                  "id": 42,
                  "type": "RepairCompleted",
                  "title": "Perbaikan mesin selesai",
                  "message": "Perbaikan mesin CNC Lathe Pompa B1 telah selesai dan mesin kembali Operasional.",
                  "referenceType": "DamageReport",
                  "referenceId": 10,
                  "isRead": false,
                  "readAt": null,
                  "createdAt": "2026-12-01T05:30:00Z"
                }
              ],
              "pageSize": 20,
              "hasMore": false,
              "nextCursor": null
            }
        """.trimIndent()
        val unreadRaw = """{"unreadCount": 3}"""

        val paged = json.decodeFromString<CursorPagedResponse<NotificationResponse>>(pagedNotificationsRaw)
        val unread = json.decodeFromString<UnreadCountResponse>(unreadRaw)

        assertEquals(1, paged.items.size)
        assertFalse(paged.hasMore)
        assertNull(paged.nextCursor)
        val item = paged.items.first()
        assertEquals(42, item.id)
        assertEquals("RepairCompleted", item.type)
        assertEquals("DamageReport", item.referenceType)
        assertEquals(10, item.referenceId)
        assertFalse(item.isRead)
        assertNull(item.readAt)
        assertEquals(3, unread.unreadCount)
    }

    @Test
    fun `apiErrorParser extracts ProblemDetails detail and ValidationProblemDetails errors`() {
        val forbiddenBody = """
            {
              "status": 403,
              "title": "Akses Ditolak",
              "detail": "Akun Anda belum di-ACC oleh SuperAdmin sehingga belum dapat login.",
              "traceId": "00-abc"
            }
        """.trimIndent()

        val validationBody = """
            {
              "status": 400,
              "title": "One or more validation errors occurred.",
              "errors": {
                "UserName": ["Username wajib diisi."],
                "Password": ["Password minimal 8 karakter."]
              }
            }
        """.trimIndent()

        val forbidden = ApiErrorParser.parseHttpError(403, forbiddenBody)
        assertTrue(forbidden is AppError.Forbidden)
        assertEquals("Akun Anda belum di-ACC oleh SuperAdmin sehingga belum dapat login.", forbidden.message)

        val validation = ApiErrorParser.parseHttpError(400, validationBody)
        assertTrue(validation is AppError.Validation)
        assertTrue(validation.message.contains("Username"))
        assertTrue(validation.message.contains("Password"))
    }
}