package com.example.myapplication.core.common

object AppConstants {
    const val MIN_SEARCH_LENGTH = 3
    const val DEFAULT_LIST_RANGE_DAYS = 30
    const val MAX_LIST_RANGE_DAYS = 366
    const val DEFAULT_MASTER_PAGE_SIZE = 20
    const val DEFAULT_CURSOR_PAGE_SIZE = 20
    const val MAX_DROPDOWN_PAGE_SIZE = 100
    const val EXCEL_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
}

object UserRoles {
    const val SUPER_ADMIN = "SuperAdmin"
    const val ADMIN = "Admin"
    const val LEADER_PRODUCTION = "LeaderProduction"
    const val MANAGER_PRODUCTION = "ManagerProduction"
    const val LEADER_MAINTENANCE = "LeaderMaintenance"
    const val MANAGER_MAINTENANCE = "ManagerMaintenance"
    const val TECHNICIAN = "Technician"

    val selfRegistrableRoles = listOf(
        ADMIN to "Administrator",
        LEADER_PRODUCTION to "Leader Production",
        MANAGER_PRODUCTION to "Manager Production",
        LEADER_MAINTENANCE to "Leader Maintenance",
        MANAGER_MAINTENANCE to "Manager Maintenance"
    )

    val allManageableRoles = selfRegistrableRoles + listOf(
        SUPER_ADMIN to "Super Admin",
        TECHNICIAN to "Teknisi"
    )

    fun displayLabel(role: String): String = when (role) {
        SUPER_ADMIN -> "Super Admin"
        ADMIN -> "Administrator"
        LEADER_PRODUCTION -> "Leader Production"
        MANAGER_PRODUCTION -> "Manager Production"
        LEADER_MAINTENANCE -> "Leader Maintenance"
        MANAGER_MAINTENANCE -> "Manager Maintenance"
        TECHNICIAN -> "Teknisi"
        else -> role
    }

    fun isOperationalRole(role: String): Boolean =
        role != ADMIN && role != SUPER_ADMIN && role != TECHNICIAN
}

object MachineStatuses {
    const val OPERASIONAL = "Operasional"
    const val RUSAK = "Rusak"
    const val PENDING = "Pending"
    const val PEMERIKSAAN = "Pemeriksaan"
    const val PERBAIKAN = "Perbaikan"

    val allStatuses = listOf(OPERASIONAL, RUSAK, PENDING, PEMERIKSAAN, PERBAIKAN)
}

enum class DashboardPeriod(val apiValue: String, val label: String) {
    TODAY("Today", "Hari Ini"),
    LAST_7_DAYS("Last7Days", "7 Hari Terakhir"),
    LAST_MONTH("LastMonth", "1 Bulan Terakhir"),
    LAST_6_MONTHS("Last6Months", "6 Bulan Terakhir"),
    LAST_YEAR("LastYear", "1 Tahun Terakhir")
}

object DangerousModeOptions {
    val options: List<Pair<Int, String>> = listOf(
        1 to "Tertabrak / Terjatuh",
        2 to "Sengatan Listrik",
        4 to "Terpental",
        8 to "Benda Berat 1",
        16 to "Benda Berat 2",
        32 to "Kandungan Kimia",
        64 to "Terjepit / Terlilit"
    )
}