package com.example.myapplication.feature.users.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyUsersScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: VerifyUsersViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.load(1) },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PageHeader(title = "Verifikasi Pengguna") {
                    if (uiState.totalItems > 0) {
                        StatusBadge("${uiState.totalItems} menunggu", Tone.Warning)
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.load(1) },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat daftar tunggu verifikasi...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.VerifiedUser,
                                title = "Semua pengguna sudah terverifikasi",
                                subtitle = "Pendaftaran akun baru yang menunggu persetujuan akan tampil di sini."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { user ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = buildString {
                                                append(user.userName ?: "-")
                                                if (!user.departmentName.isNullOrBlank()) append(" · ${user.departmentName}")
                                                if (!user.lineName.isNullOrBlank()) append(" · ${user.lineName}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AppTag(text = UserRoles.displayLabel(user.role), primary = true)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = user.phone ?: "-",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.verifyUser(user.id, user.role, user.departmentId, user.lineId)
                                        },
                                        enabled = !uiState.isSubmitting,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Verifikasi", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "pengguna",
                                currentPage = uiState.page,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}