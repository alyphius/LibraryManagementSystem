package com.workineh.librarymanagement.ui.screens.borrowing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.Borrowing
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.BorrowingListViewModel
import com.workineh.librarymanagement.viewmodel.IssueViewModel
import com.workineh.librarymanagement.viewmodel.appVm

@Composable
fun statusLabel(status: String): String = when (status) {
    "overdue" -> stringResource(R.string.status_overdue)
    "returned" -> stringResource(R.string.status_returned)
    else -> stringResource(R.string.status_issued)
}

@Composable
fun BorrowingRow(b: Borrowing, showMember: Boolean, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val currency = stringResource(R.string.currency)
    AppCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(b.bookTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (showMember) Text("${b.memberName} · ${b.memberCode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.issued_on, b.issueDate) + "  ·  " + stringResource(R.string.due_on, b.dueDate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                b.returnDate?.let { Text(stringResource(R.string.returned_on, it), style = MaterialTheme.typography.bodySmall, color = Emerald) }
                if (b.overdueDays > 0) Text(stringResource(R.string.overdue_days_n, b.overdueDays), style = MaterialTheme.typography.bodySmall, color = Coral)
                if (b.fineAmount > 0) Text(stringResource(R.string.fine_label, money(currency, b.fineAmount)) + " · " + b.fineStatus, style = MaterialTheme.typography.bodySmall, color = Amber)
                StatusChip(statusLabel(b.displayStatus), statusColor(b.displayStatus), Modifier.padding(top = 4.dp))
            }
            if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
        }
    }
}

@Composable
fun BorrowingsScreen(container: AppContainer, onBack: () -> Unit, onIssue: () -> Unit) {
    val vm = appVm { BorrowingListViewModel(container, 0, "") }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)
    ScreenScaffold(stringResource(R.string.title_borrowings), onBack, host, floatingActionButton = { Fab(onIssue) }) { pad ->
        PagedColumn(ui, vm::reload, vm::loadMore, { EmptyState(Icons.Filled.SwapHoriz, stringResource(R.string.empty_borrowings_title)) }, Modifier.padding(pad),
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchField(query, { vm.query.value = it }, stringResource(R.string.search_borrowings_hint), Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp))
                    FilterChips(listOf("" to stringResource(R.string.all), "issued" to stringResource(R.string.filter_issued), "overdue" to stringResource(R.string.filter_overdue), "returned" to stringResource(R.string.filter_returned)), status, { vm.status.value = it })
                }
            }) { BorrowingRow(it, showMember = true) }
    }
}

@Composable
fun <T> PickerDialog(title: String, items: List<T>, label: (T) -> String, sub: @Composable (T) -> String, onSearch: (String) -> Unit, onPick: (T) -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(24.dp), title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(q, { q = it; onSearch(it) }, stringResource(R.string.action_search))
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(items) { item ->
                        Column(Modifier.fillMaxWidth().clickable { onPick(item) }.padding(vertical = 10.dp)) {
                            Text(label(item), style = MaterialTheme.typography.titleMedium)
                            Text(sub(item), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun PickerField(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, error: String?, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(icon, null) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) }, shape = RoundedCornerShape(16.dp), isError = error != null, supportingText = error?.let { { Text(it) } },
        )
        Box(Modifier.matchParentSize().padding(bottom = if (error != null) 20.dp else 0.dp).clickable(onClick = onClick))
    }
}

@Composable
fun IssueScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = appVm { IssueViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var notes by rememberSaveable { mutableStateOf("") }
    var pickMember by remember { mutableStateOf(false) }
    var pickBook by remember { mutableStateOf(false) }
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)
    LaunchedEffect(ui.done) { if (ui.done) onBack() }

    ScreenScaffold(stringResource(R.string.title_issue), onBack, host) { pad ->
        FormColumn(Modifier.padding(pad)) {
            PickerField(stringResource(R.string.issue_member), ui.member?.let { "${it.fullName} (${it.memberCode})" } ?: "", Icons.Filled.Person, ui.errors["member"]) { pickMember = true }
            PickerField(stringResource(R.string.issue_book), ui.book?.let { "${it.title} · " + stringResource(R.string.available_n, it.availableCopies) } ?: "", Icons.Filled.MenuBook, ui.errors["book"]) { pickBook = true }
            DateField(stringResource(R.string.issue_due_date), ui.dueDate, vm::setDue, error = ui.errors["due_date"])
            AppTextField(notes, { notes = it }, stringResource(R.string.issue_notes), icon = Icons.Filled.Notes)
            GradientButton(stringResource(R.string.issue_action), { vm.submit(notes) }, loading = ui.saving, icon = Icons.Filled.Check)
        }
    }
    if (pickMember) PickerDialog(stringResource(R.string.select_member), ui.members, { it.fullName }, { "${it.memberCode} · ${it.department.orEmpty()}" }, vm::searchMembers, { vm.pickMember(it); pickMember = false }, { pickMember = false })
    if (pickBook) PickerDialog(stringResource(R.string.select_book), ui.books, { it.title }, { it.authors + " · " + stringResource(R.string.available_n, it.availableCopies) }, vm::searchBooks, { vm.pickBook(it); pickBook = false }, { pickBook = false })
}
