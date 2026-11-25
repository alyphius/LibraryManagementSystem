
package com.workineh.librarymanagement.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.workineh.librarymanagement.BuildConfig
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.UserProfile
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.viewmodel.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape

// ---------------------------------------------------------
// PREMIUM COLOR PALETTE
// ---------------------------------------------------------

private val ProfileWhite = Color(0xFFFFFFFF)
private val ProfileCard = Color.White
private val ProfileBlue = Color(0xFF3157D5)
private val ProfileLavender = Color(0xFF8064D9)
private val ProfileNavy = Color(0xFF172B4D)
private val ProfileIceBlue = Color(0xFFEAF2FF)
private val ProfileGray = Color(0xFF64748B)

// ---------------------------------------------------------
// PROFILE SCREEN
// ---------------------------------------------------------

@Composable
fun ProfileScreen(container: AppContainer) {
    val vm = appVm { ProfileViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle("system")

    var showPassword by remember { mutableStateOf(false) }
    val host = remember { SnackbarHostState() }

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.uploadProfilePhoto(it) }
    }

    ScreenScaffold(
        stringResource(R.string.nav_profile),
        null,
        host
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val p = ui.profile

            when {
                ui.loading -> {
                    LoadingBox(Modifier.padding(pad))
                }

                p == null -> {
                    ErrorState(
                        ui.error ?: stringResource(R.string.err_unknown),
                        vm::load,
                        Modifier.padding(pad)
                    )
                }

                else -> {
                    var name by rememberSaveable(p.id) {
                        mutableStateOf(p.fullName)
                    }

                    var phone by rememberSaveable(p.id) {
                        mutableStateOf(p.phone.orEmpty())
                    }

                    var address by rememberSaveable(p.id) {
                        mutableStateOf(p.address.orEmpty())
                    }

                    var dept by rememberSaveable(p.id) {
                        mutableStateOf(p.departmentId ?: 0)
                    }
                    var customDepartment by rememberSaveable(p.id) {
                        mutableStateOf("")
                    }

                    val isMember = p.role.equals(
                        "member",
                        ignoreCase = true
                    )

                    val photoUrl = profilePhotoUrl(p.profilePhoto)

                    FormColumn(Modifier.padding(pad)) {

                        ProfileHeader(
                            profile = p,
                            photoUrl = photoUrl
                        )

                        if (!isMember) {
                            ProfilePhotoSection(
                                uploading = ui.saving,
                                onPickPhoto = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            )
                        }

                        SectionTitle(stringResource(R.string.profile_edit))

                        AppTextField(
                            name,
                            { name = it },
                            stringResource(R.string.full_name),
                            icon = Icons.Filled.Person,
                            error = ui.errors["full_name"]
                        )

                        AppTextField(
                            phone,
                            { phone = it },
                            stringResource(R.string.phone),
                            icon = Icons.Filled.Phone,
                            keyboardType = KeyboardType.Phone
                        )

                        if (isMember) {
                            AppTextField(
                                address,
                                { address = it },
                                stringResource(R.string.address),
                                icon = Icons.Filled.Home
                            )

                            DropdownField(
                                stringResource(R.string.department),
                                ui.departments.map { it.id to it.name } + (-1 to "Other"),
                                dept,
                                {
                                    dept = it
                                    if (it != -1) {
                                        customDepartment = ""
                                    }
                                },
                                allowNone = true
                            )

                            if (dept == -1) {
                                OutlinedTextField(
                                    value = customDepartment,
                                    onValueChange = { customDepartment = it },
                                    label = { Text("Enter new department name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            ProfilePhotoSection(
                                uploading = ui.saving,
                                onPickPhoto = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            )
                        }

                        GradientButton(
                            stringResource(R.string.action_save),
                            {
                                vm.save(
                                    name,
                                    phone,
                                    address,
                                    dept,
                                    customDepartment
                                )
                            },
                            loading = ui.saving,
                            icon = Icons.Filled.Save
                        )

                        OutlinedButton(
                            onClick = { showPassword = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = ProfileBlue
                            )
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    R.string.profile_change_password
                                )
                            )
                        }

                        SectionTitle(stringResource(R.string.theme))

                        FilterChips(
                            listOf(
                                "system" to stringResource(R.string.theme_system),
                                "light" to stringResource(R.string.theme_light),
                                "dark" to stringResource(R.string.theme_dark)
                            ),
                            theme,
                            vm::setTheme,
                            Modifier.padding(horizontal = 0.dp)
                        )

                        GradientButton(
                            stringResource(R.string.action_logout),
                            vm::logout,
                            brush = CoralGradient,
                            icon = Icons.Filled.Logout
                        )
                    }
                }
            }
        }
    }

    if (showPassword) {
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPassword = false },
            title = {
                Text(
                    stringResource(R.string.profile_change_password),
                    color = ProfileNavy
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppTextField(
                        currentPassword,
                        { currentPassword = it },
                        stringResource(R.string.current_password),
                        password = true,
                        error = ui.errors["current_password"]
                    )

                    AppTextField(
                        newPassword,
                        { newPassword = it },
                        stringResource(R.string.new_password),
                        password = true,
                        error = ui.errors["new_password"]
                    )

                    AppTextField(
                        confirmPassword,
                        { confirmPassword = it },
                        stringResource(R.string.confirm_password),
                        password = true,
                        error = ui.errors["confirm"]
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.changePassword(
                            currentPassword,
                            newPassword,
                            confirmPassword
                        )
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = ProfileBlue
                    )
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPassword = false }
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

// ---------------------------------------------------------
// PROFILE HEADER
// ---------------------------------------------------------

@Composable
private fun ProfileHeader(
    profile: UserProfile,
    photoUrl: String?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFBBD4FF), // Blue
                        Color(0xFFC9EED9), // Green
                        Color(0xFFDCCBFF), // Violet
                        Color.White,
                        Color.White
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF3157D5),
                            Color(0xFF249B68),
                            Color(0xFF8064D9)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = profile.fullName
                    .trim()
                    .take(1)
                    .uppercase(),
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge
            )

            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Profile photo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Text(
            text = profile.fullName,
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFF172B4D)
        )

        Text(
            text = profile.email,
            color = Color(0xFF64748B),
            style = MaterialTheme.typography.bodyMedium
        )

        val roleLabel = when (profile.role.lowercase()) {
            "admin" -> stringResource(R.string.role_admin)
            "librarian" -> stringResource(R.string.role_librarian)
            else -> stringResource(R.string.role_member)
        }

        StatusChip(roleLabel, Color(0xFF8064D9))

        if (!profile.memberCode.isNullOrBlank()) {
            Text(
                text = profile.memberCode,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
        }

        if (!profile.department.isNullOrBlank()) {
            Text(
                text = profile.department,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
        }
    }
}
// ---------------------------------------------------------
// PROFILE PHOTO SECTION
// ---------------------------------------------------------

@Composable
private fun ProfilePhotoSection(
    uploading: Boolean,
    onPickPhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                ProfileCard,
                MaterialTheme.shapes.large
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionTitle("Profile photo")

        Text(
            text = "Choose a photo from your phone gallery",
            style = MaterialTheme.typography.bodySmall,
            color = ProfileGray
        )

        OutlinedButton(
            onClick = onPickPhoto,
            enabled = !uploading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ProfileBlue
            )
        ) {
            if (uploading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = ProfileBlue
                )

                Spacer(Modifier.width(8.dp))
                Text("Uploading photo...")
            } else {
                Icon(
                    Icons.Filled.AddAPhoto,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))
                Text("Add or change profile photo")
            }
        }
    }
}

// ---------------------------------------------------------
// PROFILE PHOTO URL
// ---------------------------------------------------------

private fun profilePhotoUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null

    val baseUrl = BuildConfig.BASE_URL
        .trimEnd('/')
        .removeSuffix("/api")
        .trimEnd('/')

    return when {
        path.startsWith("http://", ignoreCase = true) ||
                path.startsWith("https://", ignoreCase = true) -> path

        path.startsWith("uploads/", ignoreCase = true) ->
            "$baseUrl/$path"

        else ->
            "$baseUrl/uploads/${path.trimStart('/')}"
    }
}

// ---------------------------------------------------------
// STAFF MANAGEMENT SCREEN
// ---------------------------------------------------------

@Composable
fun StaffScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val vm = appVm { StaffViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()

    var editing by remember {
        mutableStateOf<UserProfile?>(null)
    }

    var creating by remember {
        mutableStateOf(false)
    }

    var deleting by remember {
        mutableStateOf<UserProfile?>(null)
    }

    val host = remember { SnackbarHostState() }

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(
        stringResource(R.string.title_staff),
        onBack,
        host,
        floatingActionButton = {
            Fab({
                vm.clearErrors()
                creating = true
            })
        }
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                ui.loading -> {
                    LoadingBox(Modifier.padding(pad))
                }

                ui.error != null -> {
                    ErrorState(
                        ui.error!!,
                        vm::load,
                        Modifier.padding(pad)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        contentPadding = PaddingValues(
                            16.dp,
                            12.dp,
                            16.dp,
                            96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            ui.items,
                            key = { it.id }
                        ) { u ->

                            AppCard(
                                Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            u.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ProfileNavy
                                        )

                                        Text(
                                            u.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ProfileGray
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatusChip(
                                                stringResource(
                                                    if (u.role == "admin") {
                                                        R.string.role_admin
                                                    } else {
                                                        R.string.role_librarian
                                                    }
                                                ),
                                                ProfileLavender
                                            )

                                            if (u.status != "active") {
                                                StatusChip(
                                                    stringResource(R.string.staff_disabled),
                                                    Coral
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            vm.clearErrors()
                                            editing = u
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            stringResource(R.string.action_edit),
                                            tint = ProfileBlue
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            deleting = u
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val u = editing

        var name by remember(u) {
            mutableStateOf(u?.fullName.orEmpty())
        }

        var email by remember(u) {
            mutableStateOf(u?.email.orEmpty())
        }

        var phone by remember(u) {
            mutableStateOf(u?.phone.orEmpty())
        }

        var role by remember(u) {
            mutableStateOf(u?.role ?: "librarian")
        }

        var disabled by remember(u) {
            mutableStateOf(u?.status == "disabled")
        }

        var pw by remember(u) {
            mutableStateOf("")
        }

        val roles = listOf(
            1 to "admin",
            2 to "librarian"
        )

        AlertDialog(
            onDismissRequest = {
                creating = false
                editing = null
            },
            title = {
                Text(
                    stringResource(R.string.title_staff),
                    color = ProfileNavy
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 460.dp)
                ) {
                    AppTextField(
                        name,
                        { name = it },
                        stringResource(R.string.full_name),
                        error = ui.errors["full_name"]
                    )

                    AppTextField(
                        email,
                        { email = it },
                        stringResource(R.string.email),
                        error = ui.errors["email"],
                        keyboardType = KeyboardType.Email
                    )

                    AppTextField(
                        phone,
                        { phone = it },
                        stringResource(R.string.phone),
                        keyboardType = KeyboardType.Phone
                    )

                    DropdownField(
                        stringResource(R.string.staff_role),
                        roles,
                        roles.first { it.second == role }.first,
                        { id ->
                            role = roles.first { it.first == id }.second
                        }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            disabled,
                            { disabled = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ProfileBlue
                            )
                        )

                        Text(
                            stringResource(R.string.staff_disabled),
                            color = ProfileNavy
                        )
                    }

                    AppTextField(
                        pw,
                        { pw = it },
                        stringResource(
                            if (u == null) {
                                R.string.password
                            } else {
                                R.string.optional_new_password
                            }
                        ),
                        password = true,
                        error = ui.errors["password"]
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !ui.saving,
                    onClick = {
                        vm.save(
                            u?.id ?: 0,
                            StaffFields(
                                name,
                                email,
                                phone,
                                role,
                                if (disabled) "disabled" else "active",
                                pw
                            )
                        ) {
                            creating = false
                            editing = null
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = ProfileBlue
                    )
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        creating = false
                        editing = null
                    }
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    deleting?.let { d ->
        ConfirmDialog(
            stringResource(R.string.confirm_delete_title),
            d.fullName + "\n" +
                    stringResource(R.string.confirm_delete_text),
            stringResource(R.string.action_delete),
            {
                vm.delete(d.id)
                deleting = null
            },
            {
                deleting = null
            },
            danger = true
        )
    }
}

// ---------------------------------------------------------
// SETTINGS SCREEN
// ---------------------------------------------------------

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val vm = appVm { SettingsViewModel(container) }

    val state by vm.state.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    val host = remember { SnackbarHostState() }

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(
        stringResource(R.string.title_settings),
        onBack,
        host
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (val s = state) {
                is Load.Loading -> {
                    LoadingBox(Modifier.padding(pad))
                }

                is Load.Error -> {
                    ErrorState(
                        s.message,
                        vm::load,
                        Modifier.padding(pad)
                    )
                }

                is Load.Ready -> {
                    var rate by remember(s.data) {
                        mutableStateOf(s.data.dailyFineRate)
                    }

                    var days by remember(s.data) {
                        mutableStateOf(s.data.loanDays)
                    }

                    var max by remember(s.data) {
                        mutableStateOf(s.data.maxBooksPerMember)
                    }

                    var block by remember(s.data) {
                        mutableStateOf(s.data.fineBlockLimit)
                    }

                    FormColumn(Modifier.padding(pad)) {

                        AppTextField(
                            rate,
                            { rate = it },
                            stringResource(R.string.setting_fine_rate),
                            icon = Icons.Filled.Paid,
                            error = errors["daily_fine_rate"],
                            keyboardType = KeyboardType.Decimal
                        )

                        AppTextField(
                            days,
                            { days = it },
                            stringResource(R.string.setting_loan_days),
                            icon = Icons.Filled.CalendarMonth,
                            error = errors["loan_days"],
                            keyboardType = KeyboardType.Number
                        )

                        AppTextField(
                            max,
                            { max = it },
                            stringResource(R.string.setting_max_books),
                            icon = Icons.Filled.MenuBook,
                            error = errors["max_books_per_member"],
                            keyboardType = KeyboardType.Number
                        )

                        AppTextField(
                            block,
                            { block = it },
                            stringResource(R.string.setting_fine_block),
                            icon = Icons.Filled.Block,
                            error = errors["fine_block_limit"],
                            keyboardType = KeyboardType.Decimal
                        )

                        GradientButton(
                            stringResource(R.string.action_save),
                            { vm.save(rate, days, max, block) },
                            loading = saving,
                            icon = Icons.Filled.Save
                        )
                    }
                }
            }
        }
    }
}
