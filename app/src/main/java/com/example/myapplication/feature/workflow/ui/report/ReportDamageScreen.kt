package com.example.myapplication.feature.workflow.ui.report

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.WorkflowMachineResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDamageScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: ReportDamageViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedMachine by remember { mutableStateOf<WorkflowMachineResponse?>(null) }
    var description by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.operationalMachines) {
        selectedMachine?.let { current ->
            if (uiState.operationalMachines.none { it.id == current.id }) {
                selectedMachine = null
            }
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val machineLabels = remember(uiState.operationalMachines) {
        uiState.operationalMachines.map { m ->
            val lines = m.assignments.joinToString(", ") { it.lineName }
            if (lines.isNotBlank()) "${m.name} ($lines)" else m.name
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingMachines && uiState.operationalMachines.isNotEmpty(),
        onRefresh = { viewModel.loadMachines() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PageHeader(title = "Lapor Kerusakan")

            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = uiState.errorMessage!!,
                    onRetry = { viewModel.loadMachines() },
                    onDismiss = viewModel::clearMessages
                )
            }

            SectionCard {
                val selectedLabel = selectedMachine?.let { m ->
                    val lines = m.assignments.joinToString(", ") { it.lineName }
                    if (lines.isNotBlank()) "${m.name} ($lines)" else m.name
                }.orEmpty()

                AppDropdownField(
                    label = "Mesin (operasional)",
                    selectedValue = selectedLabel,
                    options = machineLabels,
                    onSelect = { label ->
                        val idx = machineLabels.indexOf(label)
                        if (idx >= 0) selectedMachine = uiState.operationalMachines[idx]
                    },
                    placeholder = when {
                        uiState.isLoadingMachines -> "Memuat daftar mesin..."
                        uiState.operationalMachines.isEmpty() -> "Tidak ada mesin berstatus Operasional"
                        else -> "Pilih mesin"
                    },
                    enabled = !uiState.isSubmitting && !uiState.isLoadingMachines && uiState.operationalMachines.isNotEmpty()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    "Deskripsi Kerusakan",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    enabled = !uiState.isSubmitting,
                    minLines = 5,
                    placeholder = { Text("Jelaskan detail kerusakan yang terjadi (minimal 5 karakter)...") },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = {
                            viewModel.submitReport(selectedMachine?.id, description) {
                                selectedMachine = null
                                description = ""
                            }
                        },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (uiState.isSubmitting) "Mengirim..." else "Kirim Laporan")
                    }
                }
            }

            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = ext.warningTextEmphasis,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Prosedur Keselamatan",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.warningTextEmphasis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "• Tekan tombol Emergency Stop (ON) pada mesin sebelum melapor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "• Catat kode error pada panel HMI jika tersedia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "• Laporan diteruskan ke Manager Production untuk penjadwalan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}