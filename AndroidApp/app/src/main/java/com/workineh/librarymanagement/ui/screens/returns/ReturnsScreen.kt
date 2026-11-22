package com.workineh.librarymanagement.ui.screens.returns

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.Borrowing
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.screens.borrowing.BorrowingRow
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.BorrowingListViewModel
import com.workineh.librarymanagement.viewmodel.appVm

@Composable
fun ReturnsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = appVm("returns") { BorrowingListViewModel(container, 0, "active") }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val result by vm.returnResult.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<Borrowing?>(null) }
    val host = remember { SnackbarHostState() }
    val currency = stringResource(R.string.currency)
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(stringResource(R.string.title_returns), onBack, host) { pad ->
        PagedColumn(ui, vm::reload, vm::loadMore, { EmptyState(Icons.Filled.TaskAlt, stringResource(R.string.empty_returns)) }, Modifier.padding(pad),
            header = { SearchField(query, { vm.query.value = it }, stringResource(R.string.search_borrowings_hint), Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp)) }) { b ->
            BorrowingRow(b, showMember = true, trailing = {
                FilledTonalButton(onClick = { confirm = b }) { Text(stringResource(R.string.return_action)) }
            })
        }
    }
    confirm?.let { b ->
        ConfirmDialog(stringResource(R.string.return_confirm_title), stringResource(R.string.return_confirm_text, b.bookTitle, b.memberName), stringResource(R.string.action_confirm),
            { vm.returnBook(b.id); confirm = null }, { confirm = null })
    }
    result?.let { r ->
        AlertDialog(
            onDismissRequest = vm::dismissResult, icon = { Icon(Icons.Filled.AssignmentReturn, null) },
            title = { Text(stringResource(R.string.status_returned)) },
            text = { Text(r.fine?.let { stringResource(R.string.fine_amount_line, it.overdueDays.toString(), money(currency, it.dailyRate), money(currency, it.amount)) } ?: stringResource(R.string.status_returned)) },
            confirmButton = { TextButton(onClick = vm::dismissResult) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}
