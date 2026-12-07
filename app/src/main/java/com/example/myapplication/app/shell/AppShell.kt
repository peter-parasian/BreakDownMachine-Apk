package com.example.myapplication.app.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.app.ProfileUpdateState
import com.example.myapplication.app.navigation.AppNavKey
import com.example.myapplication.app.navigation.RolePermissions
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.core.ui.components.AppDialog
import com.example.myapplication.core.ui.components.AppLogo
import com.example.myapplication.core.ui.components.ConfirmActionDialog
import com.example.myapplication.core.ui.components.ErrorBanner
import com.example.myapplication.core.ui.components.InfoBanner
import com.example.myapplication.core.ui.components.ThemeToggle
import com.example.myapplication.core.ui.components.Tone
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

private data class NavEntry(
    val route: AppNavKey,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val warningBadge: Boolean = false
)

@Composable
fun AppShell(
    user: UserResponse,
    currentRoute: AppNavKey,
    onNavigate: (AppNavKey) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    isOnline: Boolean,
    unreadNotifications: Int,
    unverifiedUsersCount: Int,
    profileState: ProfileUpdateState,
    onUpdateProfile: (name: String, phone: String, avatarUrl: String?) -> Unit,
    onClearProfileFeedback: () -> Unit,
    onLogout: () -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val ext = LocalExtendedColors.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(profileState.successMessage) {
        if (profileState.successMessage != null) {
            showProfileDialog = false
            snackbarHostState.showSnackbar(profileState.successMessage)
            onClearProfileFeedback()
        }
    }

    fun navigateAndClose(route: AppNavKey) {
        onNavigate(route)
        scope.launch { drawerState.close() }
    }

    val initials = remember(user.name) {
        user.name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "U" }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(0.dp),
                modifier = Modifier.width(282.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLogo(size = 32.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BreakDownMachine",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Maintenance OS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { scope.launch { drawerState.close() } },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup menu", modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = ext.borderColor)

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.warningBgSubtle,
                    border = BorderStroke(1.dp, ext.warningBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Engineering,
                            contentDescription = null,
                            tint = ext.warningTextEmphasis,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Gunakan APD lengkap!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.warningTextEmphasis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    NavSectionLabel("Menu")
                    val menuItems = buildList {
                        add(NavEntry(AppNavKey.Home, AppNavKey.Home.title, Icons.Default.Home))
                        if (RolePermissions.canViewDashboard(user.role)) {
                            add(NavEntry(AppNavKey.Dashboard, AppNavKey.Dashboard.title, Icons.Default.ShowChart))
                        }
                        add(
                            NavEntry(
                                AppNavKey.Notifications,
                                AppNavKey.Notifications.title,
                                Icons.Default.Notifications,
                                badgeCount = unreadNotifications
                            )
                        )
                    }
                    menuItems.forEach { entry ->
                        NavDrawerItem(
                            entry = entry,
                            active = currentRoute == entry.route,
                            onClick = { navigateAndClose(entry.route) }
                        )
                    }

                    val showAdminSection = RolePermissions.canManageMasterData(user.role) ||
                            RolePermissions.canViewTechnicians(user.role)
                    if (showAdminSection) {
                        NavSectionLabel("Administrasi")
                        val adminItems = buildList {
                            if (RolePermissions.canManageMasterData(user.role)) {
                                add(NavEntry(AppNavKey.BusinessUnits, AppNavKey.BusinessUnits.title, Icons.Default.Business))
                                add(NavEntry(AppNavKey.ProductionLines, AppNavKey.ProductionLines.title, Icons.Default.Factory))
                                add(NavEntry(AppNavKey.Machines, AppNavKey.Machines.title, Icons.Default.PrecisionManufacturing))
                            }
                            if (RolePermissions.canViewTechnicians(user.role)) {
                                val userLabel = if (RolePermissions.canManageUsers(user.role)) {
                                    "Manajemen User"
                                } else {
                                    "Daftar Teknisi"
                                }
                                add(NavEntry(AppNavKey.Users, userLabel, Icons.Default.ManageAccounts))
                            }
                            if (RolePermissions.canManageUsers(user.role)) {
                                add(
                                    NavEntry(
                                        AppNavKey.VerifyUsers,
                                        AppNavKey.VerifyUsers.title,
                                        Icons.Default.VerifiedUser,
                                        badgeCount = unverifiedUsersCount,
                                        warningBadge = true
                                    )
                                )
                            }
                        }
                        adminItems.forEach { entry ->
                            NavDrawerItem(
                                entry = entry,
                                active = currentRoute == entry.route,
                                onClick = { navigateAndClose(entry.route) }
                            )
                        }
                    }

                    if (RolePermissions.canViewDamageReports(user.role)) {
                        NavSectionLabel("Operasional")
                        val opsItems = buildList {
                            if (RolePermissions.canReportDamage(user.role)) {
                                add(NavEntry(AppNavKey.ReportDamage, "Lapor Kerusakan", Icons.Default.EditNote))
                            }
                            if (RolePermissions.canManageRepairSchedules(user.role)) {
                                add(NavEntry(AppNavKey.RepairSchedules, "Mesin Rusak", Icons.Default.Build))
                            } else if (RolePermissions.canReportDamage(user.role)) {
                                add(NavEntry(AppNavKey.RepairSchedules, "Status Penjadwalan", Icons.Default.Schedule))
                            }
                            if (RolePermissions.canApproveRepairSchedules(user.role)) {
                                add(NavEntry(AppNavKey.PendingApprovals, "Jadwal Perbaikan", Icons.Default.EventAvailable))
                            }
                            if (RolePermissions.canViewKytAndLogs(user.role)) {
                                val kytTitle = if (RolePermissions.canReviewKyt(user.role)) {
                                    "Persetujuan KYT"
                                } else {
                                    "Dokumen KYT"
                                }
                                val logTitle = if (RolePermissions.canCompleteRepair(user.role)) {
                                    "Perbaikan Selesai"
                                } else {
                                    "Log Perbaikan"
                                }
                                add(NavEntry(AppNavKey.KytReviews, kytTitle, Icons.Default.AssignmentTurnedIn))
                                add(NavEntry(AppNavKey.CompletedRepairs, logTitle, Icons.Default.CheckCircle))
                            }
                        }
                        opsItems.forEach { entry ->
                            NavDrawerItem(
                                entry = entry,
                                active = currentRoute == entry.route,
                                onClick = { navigateAndClose(entry.route) }
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = ext.borderColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .clickable {
                            onClearProfileFeedback()
                            showProfileDialog = true
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ext.primaryBgSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!user.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = user.avatarUrl,
                                contentDescription = user.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.primaryTextEmphasis
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(UserRoles.displayLabel(user.role))
                                if (!user.departmentName.isNullOrBlank()) {
                                    append(" · ${user.departmentName}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { showLogoutConfirm = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ext.borderColor),
                        color = Color.Transparent,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Keluar",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.ime),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(54.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    onClick = { scope.launch { drawerState.open() } },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, ext.borderColor),
                                    color = Color.Transparent,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Buka navigasi",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentRoute.section,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "/",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = currentRoute.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box {
                                    Surface(
                                        onClick = { onNavigate(AppNavKey.Notifications) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ext.borderColor),
                                        color = Color.Transparent,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = "Notifikasi",
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    if (unreadNotifications > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-4).dp)
                                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error)
                                                .padding(horizontal = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (unreadNotifications > 99) "99+" else "$unreadNotifications",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                ThemeToggle(darkTheme = darkTheme, onToggle = onToggleTheme)
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = ext.borderColor)
                        if (!isOnline) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                InfoBanner(
                                    message = "Tidak ada koneksi internet. Pastikan jaringan aktif untuk menyinkronkan data.",
                                    tone = Tone.Warning
                                )
                            }
                        }
                    }
                }
            },
            content = content
        )
    }

    if (showProfileDialog) {
        EditOwnProfileDialog(
            user = user,
            profileState = profileState,
            onDismiss = {
                onClearProfileFeedback()
                showProfileDialog = false
            },
            onSave = { name, phone, avatarUrl ->
                onUpdateProfile(name, phone, avatarUrl)
            }
        )
    }

    if (showLogoutConfirm) {
        ConfirmActionDialog(
            title = "Keluar dari Akun",
            message = "Anda akan keluar dari sesi saat ini dan perlu login kembali untuk mengakses aplikasi.",
            confirmLabel = "Keluar",
            isDestructive = true,
            onDismiss = { showLogoutConfirm = false },
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            }
        )
    }
}

@Composable
private fun EditOwnProfileDialog(
    user: UserResponse,
    profileState: ProfileUpdateState,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, avatarUrl: String?) -> Unit
) {
    var name by remember(user.id) { mutableStateOf(user.name) }
    var phone by remember(user.id) { mutableStateOf(user.phone.orEmpty()) }
    var avatarUrl by remember(user.id) { mutableStateOf(user.avatarUrl.orEmpty()) }

    AppDialog(
        title = "Profil Saya",
        onDismiss = { if (!profileState.isSubmitting) onDismiss() },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !profileState.isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = { onSave(name, phone, avatarUrl.ifBlank { null }) },
                enabled = !profileState.isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (profileState.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan Profil")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!profileState.errorMessage.isNullOrBlank()) {
                ErrorBanner(message = profileState.errorMessage)
            }
            Text(
                text = "Username: ${user.userName ?: "-"} · ${UserRoles.displayLabel(user.role)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!user.departmentName.isNullOrBlank()) {
                Text(
                    text = "Unit: ${user.departmentName}${if (!user.lineName.isNullOrBlank()) " · ${user.lineName}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("Nama Lengkap", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                singleLine = true,
                placeholder = { Text("Contoh: 081234567890") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Avatar URL (opsional)", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = avatarUrl,
                onValueChange = { avatarUrl = it },
                singleLine = true,
                placeholder = { Text("https://...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NavSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun NavDrawerItem(
    entry: NavEntry,
    active: Boolean,
    onClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ext.primaryBgSubtle else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = entry.icon,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = entry.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (active) ext.primaryTextEmphasis
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (entry.badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (entry.warningBadge) ext.warningBgSubtle else MaterialTheme.colorScheme.error)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (entry.badgeCount > 99) "99+" else "${entry.badgeCount}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.warningBadge) ext.warningTextEmphasis else Color.White
                )
            }
        }
    }
}