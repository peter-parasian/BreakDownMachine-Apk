package com.example.myapplication.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.MachineAssignmentRequest
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UserResponse
import com.example.myapplication.ui.state.BusinessUnitsViewModel
import com.example.myapplication.ui.state.MachinesViewModel
import com.example.myapplication.ui.state.ProductionLinesViewModel
import com.example.myapplication.ui.state.UsersViewModel
import com.example.myapplication.ui.state.VerifyUsersViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessUnitsScreen(
    viewModel: BusinessUnitsViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var editingUnit by remember { mutableStateOf<DepartmentResponse?>(null) }
    var deletingUnit by remember { mutableStateOf<DepartmentResponse?>(null) }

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
        onRefresh = { viewModel.load() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PageHeader(title = "Unit Bisnis") }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.load() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SectionCard(title = "Tambah Baru") {
                    Text("Nama Unit Bisnis", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Departemen Elektronik") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = { viewModel.create(newName) { newName = "" } },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Daftar Unit Bisnis", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari unit bisnis..."
                    )
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat unit bisnis...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Business,
                                title = "Belum ada unit bisnis",
                                subtitle = "Tambahkan unit bisnis baru atau ubah kata kunci pencarian."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { bu ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bu.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "#${bu.id}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editingUnit = bu },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = { deletingUnit = bu },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "unit bisnis",
                                currentPage = uiState.page,
                                pageSize = uiState.pageSize,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingUnit?.let { unit ->
        var editName by remember(unit.id) { mutableStateOf(unit.name) }
        AppDialog(
            title = "Edit Unit Bisnis",
            onDismiss = { if (!uiState.isSubmitting) editingUnit = null },
            footer = {
                OutlinedButton(
                    onClick = { editingUnit = null },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { viewModel.update(unit.id, editName) { editingUnit = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Text("Nama Unit Bisnis", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = editName, onValueChange = { editName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }

    deletingUnit?.let { unit ->
        ConfirmActionDialog(
            title = "Hapus Unit Bisnis",
            message = "Apakah Anda yakin ingin menghapus '${unit.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingUnit = null },
            onConfirm = { viewModel.delete(unit.id) { deletingUnit = null } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionLinesScreen(
    viewModel: ProductionLinesViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf<DepartmentResponse?>(null) }
    var editingLine by remember { mutableStateOf<LineResponse?>(null) }
    var deletingLine by remember { mutableStateOf<LineResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.departments) {
        selectedDept = selectedDept?.let { current ->
            uiState.departments.firstOrNull { it.id == current.id }
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.refreshAll() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PageHeader(title = "Lini Produksi") }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.refreshAll() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SectionCard(title = "Tambah Baru") {
                    Text("Nama Lini Produksi", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Lini Pompa 3") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppDropdownField(
                        label = "Unit Bisnis",
                        selectedValue = selectedDept?.name.orEmpty(),
                        options = uiState.departments.map { it.name },
                        onSelect = { name -> selectedDept = uiState.departments.firstOrNull { it.name == name } },
                        placeholder = "Pilih unit bisnis",
                        enabled = !uiState.isSubmitting
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                viewModel.create(selectedDept?.id, newName) {
                                    newName = ""
                                    selectedDept = null
                                }
                            },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Daftar Lini Produksi", contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filterLabel = uiState.departments.firstOrNull { it.id == uiState.filterDepartmentId }?.name ?: "Semua unit bisnis"
                        AppDropdownField(
                            selectedValue = filterLabel,
                            options = listOf("Semua unit bisnis") + uiState.departments.map { it.name },
                            onSelect = { selected ->
                                val id = if (selected == "Semua unit bisnis") null
                                else uiState.departments.firstOrNull { it.name == selected }?.id
                                viewModel.setDepartmentFilter(id)
                            }
                        )
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari lini atau unit bisnis..."
                        )
                    }
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat lini produksi...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Factory,
                                title = "Belum ada lini produksi",
                                subtitle = "Tambahkan lini produksi atau ubah filter."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { pl ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AppTag(text = pl.departmentName)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { editingLine = pl },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = { deletingLine = pl },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "lini produksi",
                                currentPage = uiState.page,
                                pageSize = uiState.pageSize,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingLine?.let { pl ->
        var editName by remember(pl.id) { mutableStateOf(pl.name) }
        var editDept by remember(pl.id) {
            mutableStateOf(uiState.departments.firstOrNull { it.id == pl.departmentId })
        }
        AppDialog(
            title = "Edit Lini Produksi",
            onDismiss = { if (!uiState.isSubmitting) editingLine = null },
            footer = {
                OutlinedButton(onClick = { editingLine = null }, enabled = !uiState.isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
                Button(
                    onClick = { viewModel.update(pl.id, editDept?.id, editName) { editingLine = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Text("Nama Lini Produksi", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = editName, onValueChange = { editName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(12.dp))
            AppDropdownField(
                label = "Unit Bisnis",
                selectedValue = editDept?.name.orEmpty(),
                options = uiState.departments.map { it.name },
                onSelect = { name -> editDept = uiState.departments.firstOrNull { it.name == name } }
            )
        }
    }

    deletingLine?.let { pl ->
        ConfirmActionDialog(
            title = "Hapus Lini Produksi",
            message = "Apakah Anda yakin ingin menghapus lini '${pl.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingLine = null },
            onConfirm = { viewModel.delete(pl.id) { deletingLine = null } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachinesScreen(
    viewModel: MachinesViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var newStatus by remember { mutableStateOf(MachineStatuses.OPERASIONAL) }
    var selectedLines by remember { mutableStateOf<List<LineResponse>>(emptyList()) }
    var linePickLabel by remember { mutableStateOf("") }
    var editingMachine by remember { mutableStateOf<MachineResponse?>(null) }
    var deletingMachine by remember { mutableStateOf<MachineResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val lineOptionsMap = remember(uiState.lines) {
        uiState.lines.associateBy { "${it.name} (${it.departmentName})" }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.refreshAll() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PageHeader(title = "Mesin") }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.refreshAll() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SectionCard(title = "Tambah Baru") {
                    Text("Nama Mesin", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Laser Marking Machine") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField(
                        label = "Status Awal",
                        selectedValue = newStatus,
                        options = MachineStatuses.allStatuses,
                        onSelect = { newStatus = it },
                        enabled = !uiState.isSubmitting
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Penempatan Lini Produksi", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        AppDropdownField(
                            selectedValue = linePickLabel,
                            options = lineOptionsMap.keys.toList(),
                            onSelect = { linePickLabel = it },
                            placeholder = "Pilih lini...",
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val line = lineOptionsMap[linePickLabel]
                                if (line != null && selectedLines.none { it.id == line.id }) {
                                    selectedLines = selectedLines + line
                                    linePickLabel = ""
                                }
                            },
                            enabled = !uiState.isSubmitting && linePickLabel.isNotBlank(),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("Tambah") }
                    }
                    if (selectedLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            selectedLines.forEach { ln ->
                                RemovableTag(
                                    text = "${ln.name} (${ln.departmentName})",
                                    onRemove = { selectedLines = selectedLines.filterNot { it.id == ln.id } }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                viewModel.create(newName, newStatus, selectedLines) {
                                    newName = ""
                                    newStatus = MachineStatuses.OPERASIONAL
                                    selectedLines = emptyList()
                                    linePickLabel = ""
                                }
                            },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Daftar Mesin", contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppDropdownField(
                            selectedValue = uiState.filterStatus ?: "Semua status",
                            options = listOf("Semua status") + MachineStatuses.allStatuses,
                            onSelect = { selected ->
                                viewModel.setStatusFilter(if (selected == "Semua status") null else selected)
                            }
                        )
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari nama mesin..."
                        )
                    }
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat data mesin...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.PrecisionManufacturing,
                                title = "Belum ada mesin",
                                subtitle = "Tambahkan mesin atau ubah filter status."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = m.assignments.joinToString(", ") { "${it.lineName} (${it.departmentName})" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(m.status ?: MachineStatuses.OPERASIONAL)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { editingMachine = m },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = { deletingMachine = m },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "mesin",
                                currentPage = uiState.page,
                                pageSize = uiState.pageSize,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingMachine?.let { m ->
        var editName by remember(m.id) { mutableStateOf(m.name) }
        var editStatus by remember(m.id) { mutableStateOf(m.status ?: MachineStatuses.OPERASIONAL) }
        var assigned by remember(m.id) {
            mutableStateOf(m.assignments.map {
                Triple(it.departmentId, it.lineId, "${it.lineName} (${it.departmentName})")
            })
        }
        var lineToAddLabel by remember { mutableStateOf("") }

        AppDialog(
            title = "Edit Mesin",
            onDismiss = { if (!uiState.isSubmitting) editingMachine = null },
            footer = {
                OutlinedButton(onClick = { editingMachine = null }, enabled = !uiState.isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        viewModel.update(
                            m.id,
                            editName,
                            editStatus,
                            assigned.map { MachineAssignmentRequest(it.first, it.second) }
                        ) { editingMachine = null }
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Nama Mesin", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(value = editName, onValueChange = { editName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

                AppDropdownField(
                    label = "Status Mesin",
                    selectedValue = editStatus,
                    options = MachineStatuses.allStatuses,
                    onSelect = { editStatus = it }
                )

                Text("Penempatan Lini Produksi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    AppDropdownField(
                        selectedValue = lineToAddLabel,
                        options = lineOptionsMap.keys.toList(),
                        onSelect = { lineToAddLabel = it },
                        placeholder = "Pilih lini...",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val line = lineOptionsMap[lineToAddLabel]
                            if (line != null && assigned.none { it.second == line.id }) {
                                assigned = assigned + Triple(line.departmentId, line.id, lineToAddLabel)
                                lineToAddLabel = ""
                            }
                        },
                        enabled = lineToAddLabel.isNotBlank(),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Tambah") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    assigned.forEach { entry ->
                        RemovableTag(
                            text = entry.third,
                            onRemove = {
                                if (assigned.size > 1) {
                                    assigned = assigned.filterNot { it.second == entry.second }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    deletingMachine?.let { m ->
        ConfirmActionDialog(
            title = "Hapus Mesin",
            message = "Apakah Anda yakin ingin menghapus mesin '${m.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingMachine = null },
            onConfirm = { viewModel.delete(m.id) { deletingMachine = null } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
    viewModel: UsersViewModel,
    currentUserId: Int,
    isSuperAdmin: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddModal by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserResponse?>(null) }
    var deletingUser by remember { mutableStateOf<UserResponse?>(null) }
    var editingTech by remember { mutableStateOf<TechnicianResponse?>(null) }
    var deletingTech by remember { mutableStateOf<TechnicianResponse?>(null) }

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
        isRefreshing = uiState.isLoading && (uiState.users.isNotEmpty() || uiState.technicians.isNotEmpty()),
        onRefresh = { viewModel.loadInitial() },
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
                PageHeader(title = if (isSuperAdmin) "Manajemen User" else "Daftar Teknisi") {
                    if (isSuperAdmin) {
                        Button(
                            onClick = { showAddModal = true },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (uiState.activeTab == 1) "Tambah Teknisi" else "Tambah User", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (isSuperAdmin) {
                item {
                    AppSegmentedControl(
                        options = listOf("Akun Pengguna (${uiState.userTotalItems})", "Teknisi (${uiState.techTotalItems})"),
                        selectedIndex = uiState.activeTab,
                        onSelect = viewModel::selectTab
                    )
                }
            }

            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isSuperAdmin && uiState.activeTab == 0) {
                            val currentRoleLabel = UserRoles.allManageableRoles
                                .firstOrNull { it.first == uiState.filterRole }?.second ?: "Semua role"
                            AppDropdownField(
                                selectedValue = currentRoleLabel,
                                options = listOf("Semua role") + UserRoles.allManageableRoles.map { it.second },
                                onSelect = { selected ->
                                    val code = UserRoles.allManageableRoles.firstOrNull { it.second == selected }?.first
                                    viewModel.setRoleFilter(code)
                                }
                            )
                        }
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = if (uiState.activeTab == 0) "Cari nama, username, telepon..." else "Cari nama teknisi..."
                        )
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadInitial() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            if (isSuperAdmin && uiState.activeTab == 0) {
                when {
                    uiState.isLoading && uiState.users.isEmpty() -> {
                        item { SectionCard { LoadingStateBox("Memuat pengguna...") } }
                    }
                    uiState.users.isEmpty() -> {
                        item {
                            SectionCard {
                                EmptyStateBox(icon = Icons.Default.People, title = "Tidak ada pengguna ditemukan")
                            }
                        }
                    }
                    else -> {
                        items(uiState.users, key = { it.id }) { user ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.borderColor),
                                shadowElevation = 1.dp
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${user.userName ?: "-"} · ${user.phone ?: "-"}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(if (user.isVerified) "Aktif" else "Menunggu ACC")
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppTag(text = UserRoles.displayLabel(user.role), primary = true)
                                        if (!user.departmentName.isNullOrBlank()) AppTag(text = user.departmentName)
                                        if (!user.lineName.isNullOrBlank()) AppTag(text = user.lineName)
                                    }
                                    if (user.role != UserRoles.TECHNICIAN) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = { editingUser = user },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Edit", style = MaterialTheme.typography.bodySmall)
                                                }
                                                if (user.id != currentUserId) {
                                                    OutlinedButton(
                                                        onClick = { deletingUser = user },
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SectionCard(contentPadding = PaddingValues(0.dp)) {
                                PaginationFooter(
                                    totalItems = uiState.userTotalItems,
                                    itemLabel = "pengguna",
                                    currentPage = uiState.userPage,
                                    totalPages = uiState.userTotalPages,
                                    onPageChange = { viewModel.loadUsers(it) }
                                )
                            }
                        }
                    }
                }
            } else {
                when {
                    uiState.isLoading && uiState.technicians.isEmpty() -> {
                        item { SectionCard { LoadingStateBox("Memuat data teknisi...") } }
                    }
                    uiState.technicians.isEmpty() -> {
                        item {
                            SectionCard {
                                EmptyStateBox(icon = Icons.Default.Engineering, title = "Belum ada teknisi")
                            }
                        }
                    }
                    else -> {
                        items(uiState.technicians, key = { it.id }) { tech ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.borderColor),
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(tech.name, style = MaterialTheme.typography.titleSmall)
                                        AppTag(text = tech.departmentName)
                                    }
                                    if (isSuperAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = { editingTech = tech },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", style = MaterialTheme.typography.bodySmall)
                                            }
                                            OutlinedButton(
                                                onClick = { deletingTech = tech },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SectionCard(contentPadding = PaddingValues(0.dp)) {
                                PaginationFooter(
                                    totalItems = uiState.techTotalItems,
                                    itemLabel = "teknisi",
                                    currentPage = uiState.techPage,
                                    totalPages = uiState.techTotalPages,
                                    onPageChange = { viewModel.loadTechnicians(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddModal) {
        AddUserOrTechnicianDialog(
            initialRoleCode = if (uiState.activeTab == 1) UserRoles.TECHNICIAN else "",
            departments = uiState.departments,
            lines = uiState.lines,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) showAddModal = false },
            onSubmit = { role, name, userName, phone, password, deptId, lineId, verified ->
                viewModel.createUserOrTechnician(
                    roleCode = role,
                    name = name,
                    userName = userName,
                    phone = phone,
                    password = password,
                    departmentId = deptId,
                    lineId = lineId,
                    autoVerify = verified
                ) { showAddModal = false }
            }
        )
    }

    editingUser?.let { u ->
        EditUserDialog(
            user = u,
            isSelf = u.id == currentUserId,
            departments = uiState.departments,
            lines = uiState.lines,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) editingUser = null },
            onSave = { name, phone, roleCode, deptId, lineId, isVerified ->
                viewModel.updateUser(u, name, phone, roleCode, deptId, lineId, isVerified) {
                    editingUser = null
                }
            }
        )
    }

    deletingUser?.let { u ->
        ConfirmActionDialog(
            title = "Hapus Pengguna",
            message = "Apakah Anda yakin ingin menghapus akun '${u.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingUser = null },
            onConfirm = { viewModel.deleteUser(u.id) { deletingUser = null } }
        )
    }

    editingTech?.let { tech ->
        var techName by remember(tech.id) { mutableStateOf(tech.name) }
        var techDept by remember(tech.id) {
            mutableStateOf(uiState.departments.firstOrNull { it.id == tech.departmentId })
        }
        AppDialog(
            title = "Edit Teknisi",
            onDismiss = { if (!uiState.isSubmitting) editingTech = null },
            footer = {
                OutlinedButton(onClick = { editingTech = null }, enabled = !uiState.isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
                Button(
                    onClick = { viewModel.updateTechnician(tech.id, techName, techDept?.id) { editingTech = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Nama Teknisi", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(value = techName, onValueChange = { techName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                AppDropdownField(
                    label = "Unit Bisnis / Departemen",
                    selectedValue = techDept?.name.orEmpty(),
                    options = uiState.departments.map { it.name },
                    onSelect = { name -> techDept = uiState.departments.firstOrNull { it.name == name } }
                )
            }
        }
    }

    deletingTech?.let { tech ->
        ConfirmActionDialog(
            title = "Hapus Teknisi",
            message = "Apakah Anda yakin ingin menghapus teknisi '${tech.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingTech = null },
            onConfirm = { viewModel.deleteTechnician(tech.id) { deletingTech = null } }
        )
    }
}

@Composable
private fun AddUserOrTechnicianDialog(
    initialRoleCode: String,
    departments: List<DepartmentResponse>,
    lines: List<LineResponse>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        roleCode: String,
        name: String,
        userName: String,
        phone: String,
        password: String,
        deptId: Int?,
        lineId: Int?,
        autoVerify: Boolean
    ) -> Unit
) {
    val creatableRoles = remember {
        UserRoles.selfRegistrableRoles + (UserRoles.TECHNICIAN to "Teknisi")
    }
    var roleCode by remember { mutableStateOf(initialRoleCode) }
    var name by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf<DepartmentResponse?>(null) }
    var selectedLine by remember { mutableStateOf<LineResponse?>(null) }
    var autoVerify by remember { mutableStateOf(true) }

    val deptLines = remember(selectedDept, lines) {
        lines.filter { it.departmentId == selectedDept?.id }
    }

    AppDialog(
        title = "Tambah User / Teknisi",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
            Button(
                onClick = {
                    onSubmit(
                        roleCode,
                        name,
                        userName,
                        phone,
                        password,
                        selectedDept?.id,
                        selectedLine?.id,
                        autoVerify
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppDropdownField(
                label = "Role",
                selectedValue = creatableRoles.firstOrNull { it.first == roleCode }?.second.orEmpty(),
                options = creatableRoles.map { it.second },
                onSelect = { label ->
                    roleCode = creatableRoles.firstOrNull { it.second == label }?.first.orEmpty()
                    if (roleCode == UserRoles.ADMIN || roleCode == UserRoles.TECHNICIAN) {
                        selectedLine = null
                    }
                },
                placeholder = "Pilih role"
            )
            Text("Nama", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

            if (roleCode != UserRoles.TECHNICIAN) {
                Text("Username", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(value = userName, onValueChange = { userName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Password", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    placeholder = { Text("Min. 8 karakter (huruf besar, kecil & angka)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (roleCode != UserRoles.ADMIN) {
                AppDropdownField(
                    label = "Unit Bisnis / Departemen",
                    selectedValue = selectedDept?.name.orEmpty(),
                    options = departments.map { it.name },
                    onSelect = { deptName ->
                        selectedDept = departments.firstOrNull { it.name == deptName }
                        selectedLine = null
                    },
                    placeholder = "Pilih departemen"
                )
            }
            if (roleCode == UserRoles.LEADER_PRODUCTION) {
                AppDropdownField(
                    label = "Lini Produksi",
                    selectedValue = selectedLine?.name.orEmpty(),
                    options = deptLines.map { it.name },
                    onSelect = { lineName -> selectedLine = deptLines.firstOrNull { it.name == lineName } },
                    placeholder = if (selectedDept == null) "Pilih departemen dulu" else "Pilih lini produksi",
                    enabled = selectedDept != null
                )
            }
            if (roleCode != UserRoles.TECHNICIAN) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoVerify, onCheckedChange = { autoVerify = it })
                    Text("Langsung verifikasi dan aktifkan akun", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun EditUserDialog(
    user: UserResponse,
    isSelf: Boolean,
    departments: List<DepartmentResponse>,
    lines: List<LineResponse>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, roleCode: String, deptId: Int?, lineId: Int?, isVerified: Boolean) -> Unit
) {
    val editableRoles = remember {
        UserRoles.allManageableRoles.filterNot { it.first == UserRoles.TECHNICIAN }
    }
    var editName by remember(user.id) { mutableStateOf(user.name) }
    var editPhone by remember(user.id) { mutableStateOf(user.phone.orEmpty()) }
    var editRole by remember(user.id) { mutableStateOf(user.role) }
    var editDept by remember(user.id) {
        mutableStateOf(departments.firstOrNull { it.id == user.departmentId })
    }
    var editLine by remember(user.id) {
        mutableStateOf(lines.firstOrNull { it.id == user.lineId })
    }
    var editVerified by remember(user.id) { mutableStateOf(user.isVerified) }

    val deptLines = remember(editDept, lines) {
        lines.filter { it.departmentId == editDept?.id }
    }

    AppDialog(
        title = "Edit User: ${user.name}",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
            Button(
                onClick = { onSave(editName, editPhone, editRole, editDept?.id, editLine?.id, editVerified) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Simpan Perubahan") }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Nama", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(value = editName, onValueChange = { editName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            AppDropdownField(
                label = "Role",
                selectedValue = UserRoles.displayLabel(editRole),
                options = editableRoles.map { it.second },
                onSelect = { label ->
                    editRole = editableRoles.firstOrNull { it.second == label }?.first ?: editRole
                    if (editRole == UserRoles.ADMIN || editRole == UserRoles.SUPER_ADMIN) {
                        editDept = null
                        editLine = null
                    } else if (editRole != UserRoles.LEADER_PRODUCTION) {
                        editLine = null
                    }
                }
            )
            if (editRole != UserRoles.ADMIN && editRole != UserRoles.SUPER_ADMIN) {
                AppDropdownField(
                    label = "Departemen",
                    selectedValue = editDept?.name.orEmpty(),
                    options = departments.map { it.name },
                    onSelect = { name ->
                        editDept = departments.firstOrNull { it.name == name }
                        editLine = null
                    }
                )
            }
            if (editRole == UserRoles.LEADER_PRODUCTION) {
                AppDropdownField(
                    label = "Lini Produksi",
                    selectedValue = editLine?.name.orEmpty(),
                    options = deptLines.map { it.name },
                    onSelect = { name -> editLine = deptLines.firstOrNull { it.name == name } },
                    enabled = editDept != null
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = editVerified,
                    onCheckedChange = { if (!isSelf) editVerified = it },
                    enabled = !isSelf
                )
                Text(
                    text = if (isSelf) "Akun sendiri selalu aktif" else "Akun terverifikasi (aktif)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyUsersScreen(
    viewModel: VerifyUsersViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var verifyTarget by remember { mutableStateOf<UserResponse?>(null) }
    var deleteTarget by remember { mutableStateOf<UserResponse?>(null) }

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
        onRefresh = { viewModel.load() },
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
                        onRetry = { viewModel.loadInitial() },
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
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { deleteTarget = user },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Tolak", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { verifyTarget = user },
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

    verifyTarget?.let { u ->
        var roleCode by remember(u.id) { mutableStateOf(u.role) }
        var dept by remember(u.id) { mutableStateOf(uiState.departments.firstOrNull { it.id == u.departmentId }) }
        var line by remember(u.id) { mutableStateOf(uiState.lines.firstOrNull { it.id == u.lineId }) }
        val deptLines = remember(dept, uiState.lines) { uiState.lines.filter { it.departmentId == dept?.id } }

        AppDialog(
            title = "Verifikasi Akun: ${u.name}",
            onDismiss = { if (!uiState.isSubmitting) verifyTarget = null },
            footer = {
                OutlinedButton(onClick = { verifyTarget = null }, enabled = !uiState.isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
                Button(
                    onClick = {
                        viewModel.verifyUser(u.id, roleCode, dept?.id, line?.id) { verifyTarget = null }
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Aktifkan Akun")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pastikan role dan unit kerja pengguna sesuai sebelum mengaktifkan akun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppDropdownField(
                    label = "Role",
                    selectedValue = UserRoles.displayLabel(roleCode),
                    options = UserRoles.selfRegistrableRoles.map { it.second },
                    onSelect = { label ->
                        roleCode = UserRoles.selfRegistrableRoles.firstOrNull { it.second == label }?.first ?: roleCode
                        if (roleCode == UserRoles.ADMIN) {
                            dept = null
                            line = null
                        } else if (roleCode != UserRoles.LEADER_PRODUCTION) {
                            line = null
                        }
                    }
                )
                if (roleCode != UserRoles.ADMIN) {
                    AppDropdownField(
                        label = "Departemen",
                        selectedValue = dept?.name.orEmpty(),
                        options = uiState.departments.map { it.name },
                        onSelect = { name ->
                            dept = uiState.departments.firstOrNull { it.name == name }
                            line = null
                        }
                    )
                }
                if (roleCode == UserRoles.LEADER_PRODUCTION) {
                    AppDropdownField(
                        label = "Lini Produksi",
                        selectedValue = line?.name.orEmpty(),
                        options = deptLines.map { it.name },
                        onSelect = { name -> line = deptLines.firstOrNull { it.name == name } },
                        enabled = dept != null
                    )
                }
            }
        }
    }

    deleteTarget?.let { u ->
        ConfirmActionDialog(
            title = "Tolak Pendaftaran",
            message = "Akun '${u.name}' (${u.userName}) akan dihapus permanen. Lanjutkan?",
            confirmLabel = "Hapus Akun",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deleteTarget = null },
            onConfirm = { viewModel.rejectAndDeleteUser(u.id) { deleteTarget = null } }
        )
    }
}