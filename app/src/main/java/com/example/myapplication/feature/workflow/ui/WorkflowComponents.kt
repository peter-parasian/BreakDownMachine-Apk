package com.example.myapplication.feature.workflow.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.core.common.DangerousModeOptions
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.KytTechnicianResponse

@Composable
fun CardActionButtonsRow(
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimaryClick: () -> Unit,
    rejectLabel: String = "Tolak",
    onRejectClick: () -> Unit,
    enabled: Boolean = true
) {
    val ext = LocalExtendedColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(thickness = 1.dp, color = ext.borderColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRejectClick,
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = rejectLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onPrimaryClick,
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RejectReasonDialog(
    title: String,
    subtitle: String,
    submitLabel: String,
    placeholder: String = "Alasan penolakan (minimal 3 karakter)...",
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage

    AppDialog(
        title = title,
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = {
                    val trimmed = reason.trim()
                    if (trimmed.length !in 3..500) {
                        localError = "Alasan penolakan harus antara 3 sampai 500 karakter."
                    } else {
                        localError = null
                        onClearError()
                        onSubmit(trimmed)
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isSubmitting) "Memproses..." else submitLabel)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!displayError.isNullOrBlank()) {
                ErrorBanner(
                    message = displayError,
                    onDismiss = {
                        localError = null
                        onClearError()
                    }
                )
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Alasan Penolakan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = reason,
                onValueChange = {
                    reason = it
                    localError = null
                    if (!errorMessage.isNullOrBlank()) onClearError()
                },
                enabled = !isSubmitting,
                minLines = 4,
                placeholder = { Text(placeholder) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal data class KytFormData(
    val technicianIds: List<Int>,
    val dangerousMode: Int,
    val analysis: String,
    val action: String,
    val prepareProcess: String,
    val preparePrediction: String,
    val prepareControl: String,
    val mainProcess: String,
    val mainPrediction: String,
    val mainControl: String,
    val confirmProcess: String,
    val confirmPrediction: String,
    val confirmControl: String
)

@Composable
internal fun KytFormDialog(
    machineName: String,
    lineName: String,
    departmentName: String,
    reporterName: String,
    fillerName: String,
    damageDescription: String,
    technicians: List<KytTechnicianResponse>,
    isLoadingTechnicians: Boolean,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (KytFormData) -> Unit
) {
    val ext = LocalExtendedColors.current
    var selectedTechIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var techPickName by remember { mutableStateOf("") }
    var analysis by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var selectedDangers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var prepP by remember { mutableStateOf("") }
    var prepPred by remember { mutableStateOf("") }
    var prepCtrl by remember { mutableStateOf("") }
    var mainP by remember { mutableStateOf("") }
    var mainPred by remember { mutableStateOf("") }
    var mainCtrl by remember { mutableStateOf("") }
    var confP by remember { mutableStateOf("") }
    var confPred by remember { mutableStateOf("") }
    var confCtrl by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayError = localError ?: errorMessage
    val scrollState = rememberScrollState()

    fun clearAllErrors() {
        localError = null
        if (!errorMessage.isNullOrBlank()) onClearError()
    }

    LaunchedEffect(displayError) {
        if (!displayError.isNullOrBlank()) {
            scrollState.animateScrollTo(0)
        }
    }

    val availableTechnicians = remember(technicians, selectedTechIds) {
        technicians.filter { it.id !in selectedTechIds }
    }
    val techById = remember(technicians) { technicians.associateBy { it.id } }
    val availableLabelMap = remember(availableTechnicians) {
        availableTechnicians.associateBy {
            if (it.departmentName.isNotBlank()) "${it.name} (${it.departmentName})" else it.name
        }
    }

    AppDialog(
        title = "Form KYT: $machineName",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = {
                    val pendingId = availableLabelMap[techPickName]?.id
                    val finalTechIds = if (pendingId != null && pendingId !in selectedTechIds) {
                        selectedTechIds + pendingId
                    } else {
                        selectedTechIds
                    }
                    val err = validateKytFields(
                        technicianIds = finalTechIds,
                        analysis = analysis,
                        action = action,
                        prepareProcess = prepP,
                        preparePrediction = prepPred,
                        prepareControl = prepCtrl,
                        mainProcess = mainP,
                        mainPrediction = mainPred,
                        mainControl = mainCtrl,
                        confirmProcess = confP,
                        confirmPrediction = confPred,
                        confirmControl = confCtrl
                    )
                    if (err != null) {
                        localError = err
                        return@Button
                    }
                    clearAllErrors()
                    val mask = selectedDangers.fold(0) { acc, flag -> acc or flag }
                    onSubmit(
                        KytFormData(
                            technicianIds = finalTechIds,
                            dangerousMode = mask,
                            analysis = analysis,
                            action = action,
                            prepareProcess = prepP,
                            preparePrediction = prepPred,
                            prepareControl = prepCtrl,
                            mainProcess = mainP,
                            mainPrediction = mainPred,
                            mainControl = mainCtrl,
                            confirmProcess = confP,
                            confirmPrediction = confPred,
                            confirmControl = confCtrl
                        )
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isSubmitting) "Menyimpan..." else "Kirim Laporan")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!displayError.isNullOrBlank()) {
                ErrorBanner(
                    message = displayError,
                    onDismiss = { clearAllErrors() }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoKvItem("Mesin", machineName, Modifier.weight(1f))
                    InfoKvItem("Lini Produksi", lineName, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoKvItem("Pelapor", reporterName, Modifier.weight(1f))
                    InfoKvItem("Pengisi KYT", fillerName, Modifier.weight(1f))
                }
                InfoKvItem("Deskripsi Kerusakan", damageDescription, Modifier.fillMaxWidth())
            }

            HorizontalDivider(color = ext.borderColor)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Teknisi", style = MaterialTheme.typography.titleSmall)
                if (departmentName.isNotBlank()) {
                    AppTag(text = departmentName)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AppDropdownField(
                    selectedValue = techPickName,
                    options = availableLabelMap.keys.toList(),
                    onSelect = { techPickName = it; clearAllErrors() },
                    placeholder = when {
                        isLoadingTechnicians -> "Memuat daftar teknisi..."
                        technicians.isEmpty() -> "Tidak ada teknisi pada departemen ini"
                        availableTechnicians.isEmpty() -> "Semua teknisi departemen sudah dipilih"
                        else -> "Pilih teknisi..."
                    },
                    enabled = availableTechnicians.isNotEmpty() && !isSubmitting && !isLoadingTechnicians,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val picked = availableLabelMap[techPickName]
                        if (picked != null && picked.id !in selectedTechIds) {
                            selectedTechIds = selectedTechIds + picked.id
                            techPickName = ""
                            clearAllErrors()
                        }
                    },
                    enabled = techPickName.isNotBlank() && !isSubmitting && !isLoadingTechnicians,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah")
                }
            }
            if (selectedTechIds.isEmpty()) {
                Text(
                    "Belum ada teknisi dipilih.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedTechIds.forEach { id ->
                        val label = techById[id]?.name ?: "Teknisi #$id"
                        RemovableTag(
                            text = label,
                            onRemove = { selectedTechIds = selectedTechIds.filterNot { it == id } }
                        )
                    }
                }
            }

            HorizontalDivider(color = ext.borderColor)
            Text("Analisis Masalah", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = analysis,
                onValueChange = { analysis = it; clearAllErrors() },
                enabled = !isSubmitting,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Tindakan Perbaikan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = action,
                onValueChange = { action = it; clearAllErrors() },
                enabled = !isSubmitting,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = ext.borderColor)
            Text("Potensi Bahaya", style = MaterialTheme.typography.titleSmall)
            DangerousModeOptions.options.forEach { (value, label) ->
                CheckChip(
                    label = label,
                    checked = value in selectedDangers,
                    onToggle = {
                        selectedDangers =
                            if (value in selectedDangers) selectedDangers - value else selectedDangers + value
                    }
                )
            }

            HorizontalDivider(color = ext.borderColor)
            KytStageFields(
                "1. Persiapan",
                prepP, { prepP = it; clearAllErrors() },
                prepPred, { prepPred = it; clearAllErrors() },
                prepCtrl, { prepCtrl = it; clearAllErrors() },
                enabled = !isSubmitting
            )
            HorizontalDivider(color = ext.borderColor)
            KytStageFields(
                "2. Pelaksanaan",
                mainP, { mainP = it; clearAllErrors() },
                mainPred, { mainPred = it; clearAllErrors() },
                mainCtrl, { mainCtrl = it; clearAllErrors() },
                enabled = !isSubmitting
            )
            HorizontalDivider(color = ext.borderColor)
            KytStageFields(
                "3. Konfirmasi",
                confP, { confP = it; clearAllErrors() },
                confPred, { confPred = it; clearAllErrors() },
                confCtrl, { confCtrl = it; clearAllErrors() },
                enabled = !isSubmitting
            )
        }
    }
}

@Composable
internal fun InfoKvItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun KytStageFields(
    stageTitle: String,
    process: String, onProcess: (String) -> Unit,
    prediction: String, onPrediction: (String) -> Unit,
    control: String, onControl: (String) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stageTitle, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = process,
            onValueChange = onProcess,
            enabled = enabled,
            minLines = 2,
            label = { Text("Proses") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = prediction,
            onValueChange = onPrediction,
            enabled = enabled,
            minLines = 2,
            label = { Text("Prediksi Bahaya") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = control,
            onValueChange = onControl,
            enabled = enabled,
            minLines = 2,
            label = { Text("Tindakan Pengendalian") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}