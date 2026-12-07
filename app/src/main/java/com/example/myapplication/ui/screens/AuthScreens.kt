package com.example.myapplication.ui.screens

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.BuildConfig
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.AppDialog
import com.example.myapplication.core.ui.components.AppDropdownField
import com.example.myapplication.core.ui.components.AppLogo
import com.example.myapplication.core.ui.components.ErrorBanner
import com.example.myapplication.core.ui.components.InfoBanner
import com.example.myapplication.core.ui.components.ThemeToggle
import com.example.myapplication.core.ui.components.Tone
import com.example.myapplication.core.ui.theme.AuthPanelDarkBg
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.ui.state.LoginViewModel
import com.example.myapplication.ui.state.RegisterViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    serverBaseUrl: String,
    sessionNotice: String?,
    onNavigateRegister: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPassword by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val passwordFocusRequester = remember { FocusRequester() }
    val usernameBringIntoView = remember { BringIntoViewRequester() }
    val passwordActionBringIntoView = remember { BringIntoViewRequester() }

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
                Text(
                    text = "BreakDownMachine",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { showServerDialog = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Pengaturan Server API",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                ThemeToggle(darkTheme = darkTheme, onToggle = onToggleTheme)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AuthPanelDarkBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Kendalikan reliabilitas mesin lini produksi secara real-time.",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 23.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dari pelaporan kerusakan hingga evaluasi keselamatan KYT.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                listOf(
                    "Pelacakan MTTR & status mesin",
                    "Standar keselamatan KYT digital"
                ).forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Sign In",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (!sessionNotice.isNullOrBlank()) {
                InfoBanner(
                    message = sessionNotice,
                    tone = Tone.Warning,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = uiState.errorMessage!!,
                    onDismiss = { viewModel.clearError() },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(usernameBringIntoView)
            ) {
                Text(
                    text = "Username",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = uiState.userName,
                    onValueChange = viewModel::onUserNameChange,
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    placeholder = { Text("Masukkan username", style = MaterialTheme.typography.bodyMedium) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { passwordFocusRequester.requestFocus() }
                    ),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                scope.launch {
                                    delay(220)
                                    usernameBringIntoView.bringIntoView()
                                }
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(passwordActionBringIntoView)
            ) {
                Text(
                    text = "Password",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = uiState.password,
                    onValueChange = viewModel::onPasswordChange,
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    placeholder = { Text("Masukkan password", style = MaterialTheme.typography.bodyMedium) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { viewModel.login() }),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password"
                            )
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(passwordFocusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                scope.launch {
                                    delay(220)
                                    passwordActionBringIntoView.bringIntoView()
                                }
                            }
                        }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = viewModel::login,
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Sign In", fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Belum punya akun? ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onNavigateRegister,
                    enabled = !uiState.isLoading,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("Sign Up", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "API: $serverBaseUrl",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (showServerDialog) {
        var urlInput by remember(serverBaseUrl) { mutableStateOf(serverBaseUrl) }
        var urlError by remember { mutableStateOf<String?>(null) }
        AppDialog(
            title = "Alamat Web API .NET",
            onDismiss = { showServerDialog = false },
            footer = {
                OutlinedButton(onClick = { showServerDialog = false }, shape = RoundedCornerShape(8.dp)) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        val validated = normalizeAndValidateServerUrl(urlInput)
                        if (validated == null) {
                            urlError = "Format URL tidak valid. Contoh: http://127.0.0.1:5127/"
                        } else {
                            viewModel.saveServerUrl(validated)
                            showServerDialog = false
                        }
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Simpan")
                }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!urlError.isNullOrBlank()) {
                    ErrorBanner(message = urlError!!)
                }
                Text(
                    text = "Gunakan http://127.0.0.1:5127/ jika memakai adb reverse tcp:5127 tcp:5127, http://10.0.2.2:5127/ untuk bridge Emulator standar, atau IP LAN komputer server untuk perangkat fisik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            urlInput = "http://127.0.0.1:5127/"
                            urlError = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ADB (127.0.0.1)", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            urlInput = "http://10.0.2.2:5127/"
                            urlError = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Emulator (10.0.2.2)", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it; urlError = null },
                    singleLine = true,
                    isError = urlError != null,
                    label = { Text("Base URL") },
                    placeholder = { Text(BuildConfig.DEFAULT_BASE_URL) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun normalizeAndValidateServerUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return BuildConfig.DEFAULT_BASE_URL
    val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
        trimmed
    } else {
        "http://$trimmed"
    }
    val cleaned = withScheme.replace(Regex("/swagger(/index\\.html)?/?$", RegexOption.IGNORE_CASE), "")
    val parsed = cleaned.toHttpUrlOrNull() ?: return null
    val normalized = parsed.toString()
    return if (normalized.endsWith("/")) normalized else "$normalized/"
}

@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onNavigateLogin: () -> Unit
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