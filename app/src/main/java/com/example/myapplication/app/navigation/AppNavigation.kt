package com.example.myapplication.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.myapplication.app.AppSessionViewModel
import com.example.myapplication.app.ProfileUpdateState
import com.example.myapplication.app.shell.AppShell
import com.example.myapplication.core.storage.SessionState
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.core.ui.components.AppLogo
import com.example.myapplication.core.ui.theme.MyApplicationTheme
import com.example.myapplication.feature.auth.ui.LoginScreen
import com.example.myapplication.feature.auth.ui.RegisterScreen
import com.example.myapplication.feature.dashboard.ui.DashboardScreen
import com.example.myapplication.feature.dashboard.ui.HomeScreen
import com.example.myapplication.feature.masterdata.ui.BusinessUnitsScreen
import com.example.myapplication.feature.masterdata.ui.MachinesScreen
import com.example.myapplication.feature.masterdata.ui.ProductionLinesScreen
import com.example.myapplication.feature.notifications.ui.NotificationsScreen
import com.example.myapplication.feature.users.ui.UsersScreen
import com.example.myapplication.feature.users.ui.VerifyUsersScreen
import com.example.myapplication.feature.workflow.ui.approval.PendingApprovalsScreen
import com.example.myapplication.feature.workflow.ui.kyt.KytReviewsScreen
import com.example.myapplication.feature.workflow.ui.repairlog.CompletedRepairsScreen
import com.example.myapplication.feature.workflow.ui.report.ReportDamageScreen
import com.example.myapplication.feature.workflow.ui.schedule.RepairSchedulesScreen
import com.example.myapplication.feature.workflow.ui.tracking.TrackingScreen

@Composable
fun AppNavigation(
    sessionViewModel: AppSessionViewModel = hiltViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sessionViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sessionViewModel.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> sessionViewModel.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val darkTheme by sessionViewModel.darkTheme.collectAsStateWithLifecycle()
    val serverBaseUrl by sessionViewModel.serverBaseUrl.collectAsStateWithLifecycle()
    val isOnline by sessionViewModel.isOnline.collectAsStateWithLifecycle()
    val unreadNotifications by sessionViewModel.unreadNotifications.collectAsStateWithLifecycle()
    val unverifiedUsersCount by sessionViewModel.unverifiedUsersCount.collectAsStateWithLifecycle()
    val profileState by sessionViewModel.profileState.collectAsStateWithLifecycle()

    MyApplicationTheme(darkTheme = darkTheme) {
        when (val state = sessionState) {
            SessionState.Initializing -> {
                SessionInitializingScreen()
            }

            is SessionState.Unauthenticated -> {
                UnauthenticatedNavigation(
                    darkTheme = darkTheme,
                    onToggleTheme = sessionViewModel::toggleTheme,
                    serverBaseUrl = serverBaseUrl,
                    sessionNotice = state.noticeMessage
                )
            }

            is SessionState.Authenticated -> {
                val user = state.user
                key(user.id) {
                    AuthenticatedNavigation(
                        user = user,
                        sessionViewModel = sessionViewModel,
                        darkTheme = darkTheme,
                        onToggleTheme = sessionViewModel::toggleTheme,
                        isOnline = isOnline,
                        unreadNotifications = unreadNotifications,
                        unverifiedUsersCount = unverifiedUsersCount,
                        profileState = profileState
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionInitializingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppLogo(size = 48.dp)
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            Text(
                text = "Memuat sesi...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UnauthenticatedNavigation(
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    serverBaseUrl: String,
    sessionNotice: String?
) {
    val backStack = rememberNavBackStack(AppNavKey.Login)

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<AppNavKey.Login> {
                LoginScreen(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    serverBaseUrl = serverBaseUrl,
                    sessionNotice = sessionNotice,
                    onNavigateRegister = {
                        if (backStack.lastOrNull() != AppNavKey.Register) {
                            backStack.add(AppNavKey.Register)
                        }
                    }
                )
            }

            entry<AppNavKey.Register> {
                RegisterScreen(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onNavigateLogin = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        } else {
                            backStack.clear()
                            backStack.add(AppNavKey.Login)
                        }
                    }
                )
            }
        }
    )
}

@Composable
private fun AuthenticatedNavigation(
    user: UserResponse,
    sessionViewModel: AppSessionViewModel,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    isOnline: Boolean,
    unreadNotifications: Int,
    unverifiedUsersCount: Int,
    profileState: ProfileUpdateState
) {
    val backStack = rememberNavBackStack(AppNavKey.Home)
    val currentRoute = (backStack.lastOrNull() as? AppNavKey) ?: AppNavKey.Home
    val snackbarHostState = remember { SnackbarHostState() }
    val latestRoute by rememberUpdatedState(currentRoute)

    fun navigateTo(target: AppNavKey) {
        if (!RolePermissions.isRouteAllowed(target, user.role)) return
        if (currentRoute == target) return

        if (target == AppNavKey.Home) {
            backStack.clear()
            backStack.add(AppNavKey.Home)
        } else {
            backStack.removeAll { it == target }
            if (backStack.firstOrNull() != AppNavKey.Home) {
                backStack.add(0, AppNavKey.Home)
            }
            backStack.add(target)
        }
    }

    LaunchedEffect(user.role, currentRoute) {
        if (!RolePermissions.isRouteAllowed(currentRoute, user.role)) {
            backStack.removeAll { key ->
                key !is AppNavKey || !RolePermissions.isRouteAllowed(key, user.role)
            }
            if (backStack.isEmpty()) {
                backStack.add(AppNavKey.Home)
            }
        }
    }

    LaunchedEffect(currentRoute) {
        sessionViewModel.refreshBadges()
    }

    LaunchedEffect(Unit) {
        sessionViewModel.newNotificationEvent.collect { newCount ->
            if (latestRoute != AppNavKey.Notifications) {
                val result = snackbarHostState.showSnackbar(
                    message = if (newCount == 1) {
                        "Anda memiliki 1 notifikasi baru belum dibaca."
                    } else {
                        "Anda memiliki $newCount notifikasi belum dibaca."
                    },
                    actionLabel = "Lihat",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    navigateTo(AppNavKey.Notifications)
                }
            }
        }
    }

    AppShell(
        user = user,
        currentRoute = currentRoute,
        onNavigate = ::navigateTo,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
        isOnline = isOnline,
        unreadNotifications = unreadNotifications,
        unverifiedUsersCount = unverifiedUsersCount,
        profileState = profileState,
        onUpdateProfile = { name, phone, avatarUrl ->
            sessionViewModel.updateOwnProfile(user.id, name, phone, avatarUrl)
        },
        onClearProfileFeedback = sessionViewModel::clearProfileFeedback,
        onLogout = {
            sessionViewModel.logout()
        },
        snackbarHostState = snackbarHostState
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLastOrNull()
                }
            },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<AppNavKey.Home> {
                    HomeScreen(
                        user = user,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.Dashboard> {
                    if (RolePermissions.canViewDashboard(user.role)) {
                        DashboardScreen(
                            canExportExcel = RolePermissions.canExportMaintenanceExcel(user.role),
                            snackbarHostState = snackbarHostState,
                            contentPadding = innerPadding
                        )
                    } else {
                        HomeScreen(
                            user = user,
                            contentPadding = innerPadding
                        )
                    }
                }

                entry<AppNavKey.Notifications> {
                    if (RolePermissions.canViewNotifications(user.role)) {
                        NotificationsScreen(
                            canOpenTarget = { notif ->
                                RolePermissions.resolveNotificationTarget(
                                    type = notif.type,
                                    referenceType = notif.referenceType,
                                    userRole = user.role
                                ) != null
                            },
                            onOpenTarget = { notif ->
                                RolePermissions.resolveNotificationTarget(
                                    type = notif.type,
                                    referenceType = notif.referenceType,
                                    userRole = user.role
                                )?.let(::navigateTo)
                            },
                            snackbarHostState = snackbarHostState,
                            contentPadding = innerPadding
                        )
                    } else {
                        HomeScreen(
                            user = user,
                            contentPadding = innerPadding
                        )
                    }
                }

                entry<AppNavKey.BusinessUnits> {
                    BusinessUnitsScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.ProductionLines> {
                    ProductionLinesScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.Machines> {
                    MachinesScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.Users> {
                    UsersScreen(
                        currentUserId = user.id,
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.VerifyUsers> {
                    VerifyUsersScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.ReportDamage> {
                    ReportDamageScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.RepairSchedules> {
                    RepairSchedulesScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.PendingApprovals> {
                    PendingApprovalsScreen(
                        currentUserName = user.name,
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.KytReviews> {
                    KytReviewsScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.CompletedRepairs> {
                    CompletedRepairsScreen(
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )
                }

                entry<AppNavKey.Tracking> {
                    if (RolePermissions.canViewTracking(user.role)) {
                        TrackingScreen(
                            user = user,
                            onNavigate = ::navigateTo,
                            snackbarHostState = snackbarHostState,
                            contentPadding = innerPadding
                        )
                    } else {
                        HomeScreen(
                            user = user,
                            contentPadding = innerPadding
                        )
                    }
                }

                entry<AppNavKey.Login> {
                    HomeScreen(user = user, contentPadding = innerPadding)
                }

                entry<AppNavKey.Register> {
                    HomeScreen(user = user, contentPadding = innerPadding)
                }
            }
        )
    }
}