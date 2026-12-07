package com.example.myapplication.feature.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.AppDropdownField
import com.example.myapplication.core.ui.components.AppLogo
import com.example.myapplication.core.ui.components.ErrorBanner
import com.example.myapplication.core.ui.components.InfoBanner
import com.example.myapplication.core.ui.components.ThemeToggle
import com.example.myapplication.core.ui.components.Tone
import com.example.myapplication.core.ui.theme.AuthPanelDarkBg
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onNavigateLogin: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPassword by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val nameBringIntoView = remember { BringIntoViewRequester() }
    val userBringIntoView = remember { BringIntoViewRequester() }
    val phoneBringIntoView = remember { BringIntoViewRequester() }
    val passwordBringIntoView = remember { BringIntoViewRequester() }

    val roleLabelMap = remember { UserRoles.selfRegistrableRoles }
    val selectedRoleLabel = roleLabelMap.firstOrNull { it.first == uiState.roleCode }?.second.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scrollState)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppLogo(size = 32.dp)
                Text("BreakDownMachine", style = MaterialTheme.typography.titleMedium)
            }
            ThemeToggle(darkTheme = darkTheme, onToggle = onToggleTheme)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AuthPanelDarkBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Alur aktivasi akun",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                listOf(
                    "1" to ("Lengkapi profil & unit kerja" to "Pilih departemen, peran, dan lini produksi."),
                    "2" to ("Verifikasi Administrator" to "Akun diaktifkan setelah diverifikasi SuperAdmin."),
                    "3" to ("Mulai operasional" to "Masuk sesuai kewenangan divisi Anda.")
                ).forEach { (step, info) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(step, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        Column {
                            Text(info.first, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text(info.second, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Sign Up", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(12.dp))

        if (!uiState.errorMessage.isNullOrBlank()) {
            ErrorBanner(
                message = uiState.errorMessage!!,
                onRetry = if (uiState.departments.isEmpty()) viewModel::loadDepartments else null,
                onDismiss = viewModel::clearFeedback,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (!uiState.successMessage.isNullOrBlank()) {
            InfoBanner(
                message = uiState.successMessage!!,
                tone = Tone.Success,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Button(
                onClick = onNavigateLogin,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text("Kembali ke Sign In")
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.bringIntoViewRequester(nameBringIntoView)) {
                    Text("Nama Lengkap", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChange,
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    scope.launch { delay(220); nameBringIntoView.bringIntoView() }
                                }
                            }
                    )
                }
                Column(modifier = Modifier.bringIntoViewRequester(userBringIntoView)) {
                    Text("Username", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = uiState.userName,
                        onValueChange = viewModel::onUserNameChange,
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: budi.santoso") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    scope.launch { delay(220); userBringIntoView.bringIntoView() }
                                }
                            }
                    )
                }
                Column(modifier = Modifier.bringIntoViewRequester(phoneBringIntoView)) {
                    Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = uiState.phone,
                        onValueChange = viewModel::onPhoneChange,
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        placeholder = { Text("0812...") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    scope.launch { delay(220); phoneBringIntoView.bringIntoView() }
                                }
                            }
                    )
                }
                AppDropdownField(
                    label = "Peran",
                    selectedValue = selectedRoleLabel,
                    options = roleLabelMap.map { it.second },
                    onSelect = { label ->
                        roleLabelMap.firstOrNull { it.second == label }?.first?.let(viewModel::onRoleSelected)
                    },
                    placeholder = "Pilih peran",
                    enabled = !uiState.isSubmitting
                )
                if (uiState.roleCode.isNotEmpty() && uiState.roleCode != UserRoles.ADMIN) {
                    AppDropdownField(
                        label = "Unit Bisnis / Departemen",
                        selectedValue = uiState.selectedDepartment?.name.orEmpty(),
                        options = uiState.departments.map { it.name },
                        onSelect = { deptName ->
                            uiState.departments.firstOrNull { it.name == deptName }?.let(viewModel::onDepartmentSelected)
                        },
                        placeholder = if (uiState.isLoadingDepartments) "Memuat departemen..." else "Pilih departemen",
                        enabled = !uiState.isSubmitting && !uiState.isLoadingDepartments
                    )
                }
                if (uiState.roleCode == UserRoles.LEADER_PRODUCTION) {
                    AppDropdownField(
                        label = "Lini Produksi",
                        selectedValue = uiState.selectedLine?.name.orEmpty(),
                        options = uiState.lines.map { it.name },
                        onSelect = { lineName ->
                            uiState.lines.firstOrNull { it.name == lineName }?.let(viewModel::onLineSelected)
                        },
                        placeholder = when {
                            uiState.selectedDepartment == null -> "Pilih departemen terlebih dahulu"
                            uiState.isLoadingLines -> "Memuat lini..."
                            else -> "Pilih lini produksi"
                        },
                        enabled = !uiState.isSubmitting && uiState.selectedDepartment != null && !uiState.isLoadingLines
                    )
                }
                Column(modifier = Modifier.bringIntoViewRequester(passwordBringIntoView)) {
                    Text("Password", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = viewModel::onPasswordChange,
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Min. 8 karakter (huruf besar, kecil & angka)") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { viewModel.submitRegistration() }),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    scope.launch { delay(220); passwordBringIntoView.bringIntoView() }
                                }
                            }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = viewModel::submitRegistration,
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Daftar Sekarang", fontWeight = FontWeight.Medium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sudah punya akun? ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onNavigateLogin, enabled = !uiState.isSubmitting) {
                        Text("Sign In", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}