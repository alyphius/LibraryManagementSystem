
package com.workineh.librarymanagement.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.BrandGradient
import com.workineh.librarymanagement.viewmodel.AuthViewModel
import com.workineh.librarymanagement.viewmodel.appVm

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    snackbar: SnackbarHostState,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(BrandGradient)
    ) {
        Box(
            Modifier
                .size(220.dp)
                .align(Alignment.TopEnd)
                .offset(80.dp, (-60).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )

        Box(
            Modifier
                .size(160.dp)
                .align(Alignment.CenterStart)
                .offset((-70).dp, 40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            Box(
                Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoStories,
                    null,
                    Modifier.size(48.dp),
                    tint = Color.White
                )
            }

            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }

        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp)
        )
    }
}

@Composable
fun LoginScreen(
    container: AppContainer,
    onRegister: () -> Unit,
    onForgot: () -> Unit,
    notice: String?
) {
    val vm = appVm { AuthViewModel(container) }

    val ui by vm.ui.collectAsStateWithLifecycle()
    val remembered by vm.rememberedEmail.collectAsStateWithLifecycle("")
    val message by vm.msg.collectAsStateWithLifecycle()

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var remember by rememberSaveable { mutableStateOf(true) }

    val host = remember { SnackbarHostState() }

    LaunchedEffect(remembered) {
        if (email.isEmpty()) email = remembered
    }

    LaunchedEffect(notice) {
        if (notice != null) host.showSnackbar(notice)
    }

    AuthSnackbarMessages(message?.text, host, vm::clearMsg)

    AuthScaffold(
        stringResource(R.string.login_title),
        stringResource(R.string.login_subtitle),
        host
    ) {
        AppTextField(
            email,
            { email = it },
            stringResource(R.string.email),
            icon = Icons.Filled.Email,
            error = ui.errors["email"],
            keyboardType = KeyboardType.Email
        )

        AppTextField(
            password,
            { password = it },
            stringResource(R.string.password),
            icon = Icons.Filled.Lock,
            error = ui.errors["password"],
            password = true
        )

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    remember,
                    { remember = it }
                )

                Text(
                    stringResource(R.string.remember_me),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            TextButton(onClick = onForgot) {
                Text(stringResource(R.string.forgot_password))
            }
        }

        GradientButton(
            stringResource(R.string.login),
            { vm.login(email, password, remember) },
            loading = ui.loading
        )

        TextButton(
            onClick = onRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.no_account))
        }
    }
}

@Composable
fun RegisterScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val vm = appVm { AuthViewModel(container) }

    val ui by vm.ui.collectAsStateWithLifecycle()
    val message by vm.msg.collectAsStateWithLifecycle()

    val departments by vm.departments.collectAsStateWithLifecycle()
    val departmentsLoading by vm.departmentsLoading.collectAsStateWithLifecycle()
    val departmentError by vm.departmentError.collectAsStateWithLifecycle()

    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var sid by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    var selectedDepartment by rememberSaveable {
        mutableStateOf("")
    }

    var customDepartment by rememberSaveable {
        mutableStateOf("")
    }

    var departmentExpanded by remember {
        mutableStateOf(false)
    }

    val host = remember { SnackbarHostState() }

    AuthSnackbarMessages(message?.text, host, vm::clearMsg)

    LaunchedEffect(ui.done) {
        if (ui.done) onBack()
    }

    val departmentOptions = listOf(
        "Computer Science",
        "Information Technology",
        "Accounting",
        "Management",
        "Business Administration",
        "Software Engineering",
        "Other"
    )

    val selectedDepartmentId = departments.firstOrNull {
        it.name.trim().equals(selectedDepartment, ignoreCase = true)
    }?.id

    AuthScaffold(
        stringResource(R.string.register_title),
        stringResource(R.string.register_subtitle),
        host
    ) {
        AppTextField(
            name,
            { name = it },
            stringResource(R.string.full_name),
            icon = Icons.Filled.Person,
            error = ui.errors["full_name"]
        )

        AppTextField(
            email,
            { email = it },
            stringResource(R.string.email),
            icon = Icons.Filled.Email,
            error = ui.errors["email"],
            keyboardType = KeyboardType.Email
        )

        AppTextField(
            sid,
            { sid = it },
            stringResource(R.string.student_id),
            icon = Icons.Filled.Badge,
            error = ui.errors["member_code"]
        )

        AppTextField(
            phone,
            { phone = it },
            stringResource(R.string.phone),
            icon = Icons.Filled.Phone,
            keyboardType = KeyboardType.Phone
        )

        // Department label - only one
        Text(
            "Department",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Department dropdown - only one
        Box(Modifier.fillMaxWidth()) {

            OutlinedTextField(
                value = selectedDepartment,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("Select department")
                },
                trailingIcon = {
                    Icon(
                        Icons.Filled.ArrowDropDown,
                        contentDescription = "Choose department"
                    )
                },
                isError = ui.errors["department_id"] != null,
                supportingText = {
                    ui.errors["department_id"]?.let {
                        Text(it)
                    }
                },
                singleLine = true
            )

            // Transparent clickable area over the field
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable {
                        departmentExpanded = true
                    }
            )

            DropdownMenu(
                expanded = departmentExpanded,
                onDismissRequest = {
                    departmentExpanded = false
                },
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                departmentOptions.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(option)
                        },
                        onClick = {
                            selectedDepartment = option
                            departmentExpanded = false

                            if (option != "Other") {
                                customDepartment = ""
                            }
                        }
                    )
                }
            }
        }

        // Department loading and error information
        if (departmentsLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    "Loading department information...",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (departmentError != null) {
            Text(
                "Could not load departments: $departmentError",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )

            TextButton(onClick = vm::loadDepartments) {
                Text("Try again")
            }
        }

        // Custom department field appears only for Other
        if (selectedDepartment == "Other") {
            AppTextField(
                customDepartment,
                { customDepartment = it },
                "Enter your department name",
                icon = Icons.Filled.Edit,
                error = ui.errors["department_name"]
            )
        }

        AppTextField(
            pw,
            { pw = it },
            stringResource(R.string.password),
            icon = Icons.Filled.Lock,
            error = ui.errors["password"],
            password = true
        )

        AppTextField(
            confirm,
            { confirm = it },
            stringResource(R.string.confirm_password),
            icon = Icons.Filled.Lock,
            error = ui.errors["confirm"],
            password = true
        )

        GradientButton(
            stringResource(R.string.register),
            {
                val isOther = selectedDepartment == "Other"

                vm.register(
                    name = name,
                    email = email,
                    studentId = sid,
                    phone = phone,
                    password = pw,
                    confirm = confirm,
                    departmentId = if (isOther) null else selectedDepartmentId,
                    customDepartment = if (isOther) customDepartment else ""
                )
            },
            loading = ui.loading
        )

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.have_account))
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val vm = appVm { AuthViewModel(container) }

    val ui by vm.ui.collectAsStateWithLifecycle()
    val message by vm.msg.collectAsStateWithLifecycle()

    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }

    val host = remember { SnackbarHostState() }

    AuthSnackbarMessages(message?.text, host, vm::clearMsg)

    LaunchedEffect(ui.done) {
        if (ui.done) onBack()
    }

    AuthScaffold(
        stringResource(R.string.forgot_title),
        stringResource(R.string.forgot_subtitle),
        host
    ) {
        AppTextField(
            email,
            { email = it },
            stringResource(R.string.email),
            icon = Icons.Filled.Email,
            error = ui.errors["email"],
            keyboardType = KeyboardType.Email,
            enabled = !ui.codeSent
        )

        if (!ui.codeSent) {
            GradientButton(
                stringResource(R.string.send_code),
                { vm.forgot(email) },
                loading = ui.loading
            )
        } else {
            ui.devCode?.let {
                Text(
                    "Dev code: $it",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            AppTextField(
                code,
                { code = it },
                stringResource(R.string.reset_code),
                icon = Icons.Filled.Pin,
                error = ui.errors["code"],
                keyboardType = KeyboardType.Number
            )

            AppTextField(
                pw,
                { pw = it },
                stringResource(R.string.new_password),
                icon = Icons.Filled.Lock,
                error = ui.errors["password"],
                password = true
            )

            GradientButton(
                stringResource(R.string.reset_password),
                { vm.reset(email, code, pw) },
                loading = ui.loading
            )
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(R.string.have_account))
        }
    }
}

@Composable
private fun AuthSnackbarMessages(
    message: String?,
    host: SnackbarHostState,
    clearMessage: () -> Unit
) {
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            host.showSnackbar(message)
            clearMessage()
        }
    }
}
