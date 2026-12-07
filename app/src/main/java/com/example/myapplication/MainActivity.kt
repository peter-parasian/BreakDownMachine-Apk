package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.core.storage.SessionState
import com.example.myapplication.core.ui.components.AppLogo
import com.example.myapplication.core.ui.theme.MyApplicationTheme
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.DashboardRepository
import com.example.myapplication.data.repository.MasterDataRepository
import com.example.myapplication.data.repository.NotificationRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.repository.WorkflowRepository
import com.example.myapplication.ui.model.AppRoute
import com.example.myapplication.ui.model.RolePermissions
import com.example.myapplication.ui.screens.*
import com.example.myapplication.ui.shell.AppShell
import com.example.myapplication.ui.state.*
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// Jembatan sementara sebelum migrasi ViewModel & Navigation 3 pada Tahap 2-4
class LegacyScreenBridge @Inject constructor(
    val sessionManager: SessionManager,
    val authRepository: AuthRepository,
    val dashboardRepository: DashboardRepository,
    val masterDataRepository: MasterDataRepository,
    val notificationRepository: NotificationRepository,
    val userRepository: UserRepository,
    val workflowRepository: WorkflowRepository
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var bridge: LegacyScreenBridge

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BreakDownMachineApp(bridge = bridge)
        }
    }
}

@Composable
fun BreakDownMachineApp(bridge: LegacyScreenBridge) {
    val sessionViewModel: AppSessionViewModel = hiltViewModel()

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

    var authRoute by remember { mutableStateOf(AppRoute.Login) }

    MyApplicationTheme(darkTheme = darkTheme) {
        when (val state = sessionState) {
            SessionState.Initializing -> {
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

            is SessionState.Unauthenticated -> {
                if (authRoute == AppRoute.Register) {
                    BackHandler { authRoute = AppRoute.Login }
                    val registerVm: RegisterViewModel = viewModel(
                        factory = viewModelFactory { RegisterViewModel(bridge.authRepository) }
                    )
                    RegisterScreen(
                        viewModel = registerVm,
                        darkTheme = darkTheme,
                        onToggleTheme = sessionViewModel::toggleTheme,
                        onNavigateLogin = { authRoute = AppRoute.Login }
                    )
                } else {
                    val loginVm: LoginViewModel = viewModel(
                        factory = viewModelFactory {
                            LoginViewModel(bridge.authRepository, bridge.sessionManager)
                        }
                    )
                    LoginScreen(
                        viewModel = loginVm,
                        darkTheme = darkTheme,
                        onToggleTheme = sessionViewModel::toggleTheme,
                        serverBaseUrl = serverBaseUrl,
                        sessionNotice = state.noticeMessage,
                        onNavigateRegister = { authRoute = AppRoute.Register }
                    )
                }
            }

            is SessionState.Authenticated -> {
                val user = state.user
                AuthenticatedViewModelScope(userId = user.id) {
                    var currentRoute by remember(user.id) { mutableStateOf(AppRoute.Home) }
                    val snackbarHostState = remember { SnackbarHostState() }
                    val latestRoute by rememberUpdatedState(currentRoute)

                    LaunchedEffect(user.role, currentRoute) {
                        if (!RolePermissions.isRouteAllowed(currentRoute, user.role)) {
                            currentRoute = AppRoute.Home
                        }
                    }

                    LaunchedEffect(currentRoute) {
                        sessionViewModel.refreshBadges()
                    }

                    LaunchedEffect(Unit) {
                        sessionViewModel.newNotificationEvent.collect { newCount ->
                            if (latestRoute != AppRoute.Notifications) {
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
                                    currentRoute = AppRoute.Notifications
                                }
                            }
                        }
                    }

                    BackHandler(enabled = currentRoute != AppRoute.Home) {
                        currentRoute = AppRoute.Home
                    }

                    AppShell(
                        user = user,
                        currentRoute = currentRoute,
                        onNavigate = { target ->
                            if (RolePermissions.isRouteAllowed(target, user.role)) {
                                currentRoute = target
                            }
                        },
                        darkTheme = darkTheme,
                        onToggleTheme = sessionViewModel::toggleTheme,
                        isOnline = isOnline,
                        unreadNotifications = unreadNotifications,
                        unverifiedUsersCount = unverifiedUsersCount,
                        profileState = profileState,
                        onUpdateProfile = { name, phone, avatarUrl ->
                            sessionViewModel.updateOwnProfile(user.id, name, phone, avatarUrl)
                        },
                        onClearProfileFeedback = sessionViewModel::clearProfileFeedback,
                        onLogout = {
                            authRoute = AppRoute.Login
                            sessionViewModel.logout()
                        },
                        snackbarHostState = snackbarHostState
                    ) { innerPadding ->
                        when (currentRoute) {
                            AppRoute.Home -> HomeScreen(
                                user = user,
                                contentPadding = innerPadding
                            )

                            AppRoute.Dashboard -> {
                                if (RolePermissions.canViewDashboard(user.role)) {
                                    val vm: DashboardViewModel = viewModel(
                                        factory = viewModelFactory {
                                            DashboardViewModel(bridge.dashboardRepository, bridge.workflowRepository)
                                        }
                                    )
                                    DashboardScreen(
                                        viewModel = vm,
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

                            AppRoute.Notifications -> {
                                val vm: NotificationsViewModel = viewModel(
                                    factory = viewModelFactory {
                                        NotificationsViewModel(
                                            notificationRepository = bridge.notificationRepository,
                                            onUnreadCountChanged = sessionViewModel::setUnreadCountLocal
                                        )
                                    }
                                )
                                NotificationsScreen(
                                    viewModel = vm,
                                    userRole = user.role,
                                    sessionUnreadCount = unreadNotifications,
                                    onNavigate = { target ->
                                        if (RolePermissions.isRouteAllowed(target, user.role)) {
                                            currentRoute = target
                                        }
                                    },
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.BusinessUnits -> {
                                val vm: BusinessUnitsViewModel = viewModel(
                                    factory = viewModelFactory { BusinessUnitsViewModel(bridge.masterDataRepository) }
                                )
                                BusinessUnitsScreen(
                                    viewModel = vm,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.ProductionLines -> {
                                val vm: ProductionLinesViewModel = viewModel(
                                    factory = viewModelFactory { ProductionLinesViewModel(bridge.masterDataRepository) }
                                )
                                ProductionLinesScreen(
                                    viewModel = vm,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.Machines -> {
                                val vm: MachinesViewModel = viewModel(
                                    factory = viewModelFactory { MachinesViewModel(bridge.masterDataRepository) }
                                )
                                MachinesScreen(
                                    viewModel = vm,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.Users -> {
                                val isSuperAdmin = user.role == UserRoles.SUPER_ADMIN
                                val vm: UsersViewModel = viewModel(
                                    factory = viewModelFactory {
                                        UsersViewModel(
                                            userRepo = bridge.userRepository,
                                            masterRepo = bridge.masterDataRepository,
                                            isSuperAdmin = isSuperAdmin,
                                            onBadgesRefresh = sessionViewModel::refreshBadges
                                        )
                                    }
                                )
                                UsersScreen(
                                    viewModel = vm,
                                    currentUserId = user.id,
                                    isSuperAdmin = isSuperAdmin,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.VerifyUsers -> {
                                val vm: VerifyUsersViewModel = viewModel(
                                    factory = viewModelFactory {
                                        VerifyUsersViewModel(
                                            userRepo = bridge.userRepository,
                                            masterRepo = bridge.masterDataRepository,
                                            onUnverifiedCountChanged = sessionViewModel::setUnverifiedCountLocal
                                        )
                                    }
                                )
                                VerifyUsersScreen(
                                    viewModel = vm,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.ReportDamage -> {
                                val vm: ReportDamageViewModel = viewModel(
                                    factory = viewModelFactory {
                                        ReportDamageViewModel(bridge.masterDataRepository, bridge.workflowRepository)
                                    }
                                )
                                ReportDamageScreen(
                                    viewModel = vm,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.RepairSchedules -> {
                                val vm: RepairSchedulesViewModel = viewModel(
                                    factory = viewModelFactory { RepairSchedulesViewModel(bridge.workflowRepository) }
                                )
                                RepairSchedulesScreen(
                                    viewModel = vm,
                                    canManage = RolePermissions.canManageRepairSchedules(user.role),
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.PendingApprovals -> {
                                val vm: PendingApprovalsViewModel = viewModel(
                                    factory = viewModelFactory {
                                        PendingApprovalsViewModel(bridge.workflowRepository, bridge.userRepository)
                                    }
                                )
                                PendingApprovalsScreen(
                                    viewModel = vm,
                                    canApproveOrReject = RolePermissions.canApproveRepairSchedules(user.role),
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.KytReviews -> {
                                val canEditPending = RolePermissions.canCreateOrEditKyt(user.role)
                                val vm: KytReviewsViewModel = viewModel(
                                    factory = viewModelFactory {
                                        KytReviewsViewModel(
                                            workflowRepo = bridge.workflowRepository,
                                            userRepo = bridge.userRepository,
                                            canEditPending = canEditPending
                                        )
                                    }
                                )
                                KytReviewsScreen(
                                    viewModel = vm,
                                    canReview = RolePermissions.canReviewKyt(user.role),
                                    canEditPending = canEditPending,
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.CompletedRepairs -> {
                                val vm: CompletedRepairsViewModel = viewModel(
                                    factory = viewModelFactory { CompletedRepairsViewModel(bridge.workflowRepository) }
                                )
                                CompletedRepairsScreen(
                                    viewModel = vm,
                                    canComplete = RolePermissions.canCompleteRepair(user.role),
                                    snackbarHostState = snackbarHostState,
                                    contentPadding = innerPadding
                                )
                            }

                            AppRoute.Login, AppRoute.Register -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedViewModelScope(
    userId: Int,
    content: @Composable () -> Unit
) {
    val owner = remember(userId) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose {
            owner.viewModelStore.clear()
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        content()
    }
}