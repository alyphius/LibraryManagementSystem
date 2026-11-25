package com.workineh.librarymanagement.ui.components
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.remote.NetworkModule
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.Dates
import com.workineh.librarymanagement.viewmodel.UiMsg
import kotlinx.coroutines.flow.StateFlow

@Composable
fun GradientButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false,
    brush: Brush = BrandGradient, icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier.fillMaxWidth().height(52.dp).clip(shape)
            .background(if (enabled) brush else Brush.linearGradient(listOf(Color.Gray, Color.Gray)))
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.5.dp)
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = Color.White)
            Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val shape = RoundedCornerShape(20.dp)
    val elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    if (onClick != null) Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors, elevation = elevation) { Column(Modifier.padding(16.dp), content = content) }
    else Card(modifier = modifier, shape = shape, colors = colors, elevation = elevation) { Column(Modifier.padding(16.dp), content = content) }
}

@Composable
fun StatCard(title: String, value: String, icon: ImageVector, brush: Brush, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(brush).padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White)
            }
            Text(value, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun AppTextField(
    value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, icon: ImageVector? = null,
    error: String? = null, keyboardType: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, minLines: Int = 1,
    password: Boolean = false, enabled: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, modifier = modifier.fillMaxWidth(), enabled = enabled,
        leadingIcon = icon?.let { { Icon(it, null) } },
        trailingIcon = if (password) {
            { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, stringResource(R.string.cd_toggle_password)) } }
        } else null,
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
        singleLine = singleLine, minLines = minLines, isError = error != null,
        supportingText = error?.let { { Text(it) } }, shape = RoundedCornerShape(16.dp),
    )
}

@Composable
fun SearchField(query: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query, onValueChange = onChange, modifier = modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(28.dp),
        placeholder = { Text(hint) }, leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, stringResource(R.string.cd_clear)) } }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.CloudOff, null, Modifier.size(56.dp), tint = Coral)
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
        GradientButton(stringResource(R.string.action_retry), onRetry, Modifier.width(160.dp), icon = Icons.Filled.Refresh)
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit, danger: Boolean = false) {
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(24.dp),
        title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = if (danger) Coral else MaterialTheme.colorScheme.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f), border = BorderStroke(1.dp, color.copy(alpha = 0.5f))) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), color = color, style = MaterialTheme.typography.bodySmall)
    }
}


@Composable
fun FilterChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(options) { (key, label) ->

            val isSelected = key == selected

            FilterChip(
                selected = isSelected,
                onClick = { onSelect(key) },
                label = {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected)
                            Color.White
                        else
                            Color(0xFF174EA6)
                    )
                },
                shape = RoundedCornerShape(50.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color(0xFFE3ECFF),
                    labelColor = Color(0xFF174EA6),
                    selectedContainerColor = Color(0xFF2457C5),
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color(0xFF9BB9ED),
                    selectedBorderColor = Color(0xFF2457C5)
                )
            )
        }
    }
}


@Composable
fun BookCover(path: String?, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val url = NetworkModule.uploadsUrl(path)
    Box(modifier.width(size).height(size * 1.4f).clip(RoundedCornerShape(12.dp)).background(BluePinkGradient), contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(model = url, contentDescription = stringResource(R.string.cd_cover), contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        else Icon(Icons.Filled.MenuBook, null, tint = Color.White, modifier = Modifier.size(size / 2))
    }
}

/** Simple dropdown; id 0 means "nothing selected". */
@Composable
fun DropdownField(label: String, options: List<Pair<Int, String>>, selectedId: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, allowNone: Boolean = false, error: String? = null) {
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selectedId }?.second ?: ""
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = current, onValueChange = {}, readOnly = true, label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) }, shape = RoundedCornerShape(16.dp), isError = error != null, supportingText = error?.let { { Text(it) } },
        )
        Box(Modifier.matchParentSize().padding(bottom = if (error != null) 20.dp else 0.dp).clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (allowNone) DropdownMenuItem(text = { Text(stringResource(R.string.none)) }, onClick = { onSelect(0); open = false })
            options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); open = false }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: String, onPick: (String) -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Filled.CalendarMonth, null) }, shape = RoundedCornerShape(16.dp), isError = error != null, supportingText = error?.let { { Text(it) } },
        )
        Box(Modifier.matchParentSize().padding(bottom = if (error != null) 20.dp else 0.dp).clickable { open = true })
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = Dates.toMillisUtc(value))
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { onPick(Dates.fromMillisUtc(it)) }; open = false }) { Text(stringResource(R.string.action_ok)) } },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String, onBack: (() -> Unit)?, snackbar: SnackbarHostState, modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}, floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) { data -> Snackbar(data, shape = RoundedCornerShape(16.dp)) } },
        floatingActionButton = floatingActionButton,
        topBar = {
            Box(Modifier.background(BrandGradient)) {
                TopAppBar(
                    title = { Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = Color.White) } },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, actionIconContentColor = Color.White, titleContentColor = Color.White),
                )
            }
        },
        content = content,
    )
}

/** Shows ViewModel messages as snackbars (success and error). */
@Composable
fun SnackbarMessages(msg: StateFlow<UiMsg?>, host: SnackbarHostState, onShown: () -> Unit) {
    val m by msg.collectAsState()
    LaunchedEffect(m) {
        m?.let {
            host.showSnackbar(it.text, duration = if (it.error) SnackbarDuration.Long else SnackbarDuration.Short)
            onShown()
        }
    }
}

@Composable
fun FormColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
fun Fab(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick, containerColor = RoyalPurple, contentColor = Color.White, shape = CircleShape) {
        Icon(Icons.Filled.Add, stringResource(R.string.cd_add))
    }
}

fun statusColor(status: String): Color = when (status) {
    "overdue", "unpaid", "suspended", "disabled" -> Coral
    "returned", "paid", "active" -> Emerald
    "partial", "expired" -> Amber
    else -> VibrantBlue
}
