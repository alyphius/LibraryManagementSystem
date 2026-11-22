package com.workineh.librarymanagement.ui.screens.members

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.Member
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.*

@Composable
fun MembersScreen(container: AppContainer, onBack: () -> Unit, onAdd: () -> Unit, onEdit: (Int) -> Unit, onHistory: (Int, String) -> Unit) {
    val vm = appVm { MembersViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<Member?>(null) }
    val host = remember { SnackbarHostState() }
    val currency = stringResource(R.string.currency)
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(stringResource(R.string.title_members), onBack, host, floatingActionButton = { Fab(onAdd) }) { pad ->
        PagedColumn(ui, vm::reload, vm::loadMore, { EmptyState(Icons.Filled.GroupOff, stringResource(R.string.empty_members_title)) }, Modifier.padding(pad),
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    SearchField(query, { vm.query.value = it }, stringResource(R.string.search_members_hint), Modifier.padding(horizontal = 16.dp))
                    FilterChips(listOf("" to stringResource(R.string.all), "active" to stringResource(R.string.member_active), "suspended" to stringResource(R.string.member_suspended), "expired" to stringResource(R.string.member_expired)), status, { vm.status.value = it })
                }
            }) { m ->
            AppCard(Modifier.fillMaxWidth()) {
                Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                Text(listOf(m.memberCode, m.department.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(listOf(m.email, m.phone.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(m.status, statusColor(m.status))
                    StatusChip(stringResource(R.string.member_borrowed_n, m.activeBorrowings), VibrantBlue)
                    if (m.outstandingFines > 0) StatusChip(money(currency, m.outstandingFines), Coral)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { onHistory(m.id, m.fullName) }) { Icon(Icons.Filled.History, stringResource(R.string.title_history)) }
                    IconButton(onClick = { onEdit(m.id) }) { Icon(Icons.Filled.Edit, stringResource(R.string.action_edit)) }
                    IconButton(onClick = { deleting = m }) { Icon(Icons.Filled.Delete, stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    deleting?.let { m -> ConfirmDialog(stringResource(R.string.confirm_delete_title), m.fullName + "\n" + stringResource(R.string.confirm_delete_text), stringResource(R.string.action_delete), { vm.delete(m.id); deleting = null }, { deleting = null }, danger = true) }
}

@Composable
fun MemberFormScreen(container: AppContainer, id: Int, onBack: () -> Unit) {
    val vm = appVm("memberform$id") { MemberFormViewModel(container, id) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)
    LaunchedEffect(ui.saved) { if (ui.saved) onBack() }

    ScreenScaffold(stringResource(if (id == 0) R.string.title_add_member else R.string.title_edit_member), onBack, host) { pad ->
        when {
            ui.loading -> LoadingBox(Modifier.padding(pad))
            ui.loadError != null -> ErrorState(ui.loadError!!, vm::load, Modifier.padding(pad))
            else -> {
                val m = ui.member
                var code by rememberSaveable { mutableStateOf(m?.memberCode.orEmpty()) }
                var name by rememberSaveable { mutableStateOf(m?.fullName.orEmpty()) }
                var email by rememberSaveable { mutableStateOf(m?.email.orEmpty()) }
                var phone by rememberSaveable { mutableStateOf(m?.phone.orEmpty()) }
                var address by rememberSaveable { mutableStateOf(m?.address.orEmpty()) }
                var dept by rememberSaveable { mutableStateOf(m?.departmentId ?: 0) }
                var status by rememberSaveable { mutableStateOf(m?.status ?: "active") }
                var pw by rememberSaveable { mutableStateOf("") }
                val statuses = listOf(1 to "active", 2 to "suspended", 3 to "expired")
                FormColumn(Modifier.padding(pad)) {
                    AppTextField(code, { code = it }, stringResource(R.string.student_id), icon = Icons.Filled.Badge, error = ui.errors["member_code"])
                    AppTextField(name, { name = it }, stringResource(R.string.full_name), icon = Icons.Filled.Person, error = ui.errors["full_name"])
                    AppTextField(email, { email = it }, stringResource(R.string.email), icon = Icons.Filled.Email, error = ui.errors["email"], keyboardType = KeyboardType.Email)
                    AppTextField(phone, { phone = it }, stringResource(R.string.phone), icon = Icons.Filled.Phone, keyboardType = KeyboardType.Phone)
                    AppTextField(address, { address = it }, stringResource(R.string.address), icon = Icons.Filled.Home)
                    DropdownField(stringResource(R.string.department), ui.departments.map { it.id to it.name }, dept, { dept = it }, allowNone = true)
                    DropdownField(stringResource(R.string.status), statuses, statuses.firstOrNull { it.second == status }?.first ?: 1, { id2 -> status = statuses.first { it.first == id2 }.second })
                    AppTextField(pw, { pw = it }, stringResource(if (id == 0) R.string.initial_password else R.string.optional_new_password), icon = Icons.Filled.Lock, error = ui.errors["password"], password = true)
                    GradientButton(stringResource(R.string.action_save), { vm.save(MemberFields(code, name, email, phone, address, dept, status, pw)) }, loading = ui.saving, icon = Icons.Filled.Save)
                }
            }
        }
    }
}
