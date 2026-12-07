package com.example.myapplication.feature.workflow.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.myapplication.core.common.DangerousModeOptions
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.KytReportResponse
import com.example.myapplication.feature.workflow.data.KytTechnicianResponse
import java.time.LocalDate

@Composable
fun DateRangeFilterRow(
    dateFrom: LocalDate,
    dateTo: LocalDate,
    onRangeChange: (LocalDate, LocalDate) -> Unit
) {
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { pickingFrom = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dari: ${DateTimeUtils.formatApiDate(dateFrom)}", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = { pickingTo = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sampai: ${DateTimeUtils.formatApiDate(dateTo)}", style = MaterialTheme.typography.bodySmall)
        }
    }

    if (pickingFrom) {
        AppDatePickerDialog(
            initialDate = dateFrom,
            onDismiss = { pickingFrom = false },
            onDateSelected = { onRangeChange(it, dateTo) }
        )
    }
    if (pickingTo) {
        AppDatePickerDialog(
            initialDate = dateTo,
            onDismiss = { pickingTo = false },
            onDateSelected = { onRangeChange(dateFrom, it) }
        )
    }
}

@Composable
fun RejectReasonDialog(
    title: String,
    subtitle: String,
    submitLabel: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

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
                Text(submitLabel)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!localError.isNullOrBlank()) {
                ErrorBanner(message = localError!!)
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Alasan Penolakan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; localError = null },
                enabled = !isSubmitting,
                minLines = 3,
                placeholder = { Text("Alasan penolakan (3–500 karakter)...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal data class KytFormData(
    val technicianIds: List<Int>,
    val dangerousMode: Int,
    val analysis: String,
    val description: String,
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
    title: String,
    subtitle: String,
    technicians: List<KytTechnicianResponse>,
    initialKyt: KytReportResponse?,
    isSubmitting: Boolean,
    submitLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (KytFormData) -> Unit
) {
    val ext = LocalExtendedColors.current
    var selectedTechIds by remember(initialKyt?.kytId) {
        mutableStateOf(initialKyt?.technicians?.map { it.id }.orEmpty())
    }
    var techPickName by remember { mutableStateOf("") }
    var analysis by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.analysis.orEmpty()) }
    var description by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.description.orEmpty()) }
    var action by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.action.orEmpty()) }
    var selectedDangers by remember(initialKyt?.kytId) {
        mutableStateOf(
            if (initialKyt == null) emptySet()
            else DangerousModeOptions.options
                .map { it.first }
                .filter { (initialKyt.dangerousMode and it) != 0 }
                .toSet()
        )
    }
    var prepP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.prepareProcess.orEmpty()) }
    var prepPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.preparePrediction.orEmpty()) }
    var prepCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.prepareControl.orEmpty()) }
    var mainP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainProcess.orEmpty()) }
    var mainPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainPrediction.orEmpty()) }
    var mainCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainControl.orEmpty()) }
    var confP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmProcess.orEmpty()) }
    var confPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmPrediction.orEmpty()) }
    var confCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmControl.orEmpty()) }

    val techMap = remember(technicians) { technicians.associateBy { it.name } }
    val techById = remember(technicians) { technicians.associateBy { it.id } }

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
                    val mask = selectedDangers.fold(0) { acc, flag -> acc or flag }
                    onSubmit(
                        KytFormData(
                            technicianIds = selectedTechIds,
                            dangerousMode = mask,
                            analysis = analysis,
                            description = description,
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
                Text(submitLabel)
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = ext.borderColor)
            Text("Teknisi Pelaksana (min. 1)", style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AppDropdownField(
                    selectedValue = techPickName,
                    options = technicians.map { it.name },
                    onSelect = { techPickName = it },
                    placeholder = if (technicians.isEmpty()) "Tidak ada teknisi" else "Pilih teknisi...",
                    enabled = technicians.isNotEmpty() && !isSubmitting,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val picked = techMap[techPickName]
                        if (picked != null && picked.id !in selectedTechIds) {
                            selectedTechIds = selectedTechIds + picked.id
                            techPickName = ""
                        }
                    },
                    enabled = techPickName.isNotBlank() && !isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Tambah") }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedTechIds.forEach { id ->
                    val label = techById[id]?.name
                        ?: initialKyt?.technicians?.firstOrNull { it.id == id }?.name
                        ?: "Teknisi #$id"
                    RemovableTag(
                        text = label,
                        onRemove = { selectedTechIds = selectedTechIds.filterNot { it == id } }
                    )
                }
            }

            HorizontalDivider(color = ext.borderColor)
            Text("Analisis Masalah *", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = analysis,
                onValueChange = { analysis = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Tindakan Perbaikan *", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = action,
                onValueChange = { action = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Catatan Tambahan (Opsional)", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                minLines = 2,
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
                "1. Persiapan *",
                prepP,
                { prepP = it },
                prepPred,
                { prepPred = it },
                prepCtrl,
                { prepCtrl = it }
            )
            KytStageFields(
                "2. Pelaksanaan *",
                mainP,
                { mainP = it },
                mainPred,
                { mainPred = it },
                mainCtrl,
                { mainCtrl = it }
            )
            KytStageFields(
                "3. Konfirmasi *",
                confP,
                { confP = it },
                confPred,
                { confPred = it },
                confCtrl,
                { confCtrl = it }
            )
        }
    }
}

@Composable
private fun KytStageFields(
    stageTitle: String,
    process: String, onProcess: (String) -> Unit,
    prediction: String, onPrediction: (String) -> Unit,
    control: String, onControl: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stageTitle, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = process,
            onValueChange = onProcess,
            label = { Text("Proses") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = prediction,
            onValueChange = onPrediction,
            label = { Text("Prediksi Bahaya") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = control,
            onValueChange = onControl,
            label = { Text("Tindakan Pengendalian") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}