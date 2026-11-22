package com.workineh.librarymanagement.ui.screens.fines

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.Fine
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.FinesViewModel
import com.workineh.librarymanagement.viewmodel.appVm

@Composable
fun FinesScreen(container: AppContainer, isStaff: Boolean, onBack: () -> Unit) {
    val vm = appVm { FinesViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    var paying by remember { mutableStateOf<Fine?>(null) }
    val checkout by vm.checkoutUrl.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(checkout) {
        checkout?.let { url ->
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            vm.urlOpened()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.checkPending() }
    val currency = stringResource(R.string.currency)
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(stringResource(R.string.title_fines), onBack, host) { pad ->
        PagedColumn(ui, vm::reload, vm::loadMore, { EmptyState(Icons.Filled.Receipt, stringResource(R.string.empty_fines_title), stringResource(R.string.empty_fines_sub)) }, Modifier.padding(pad),
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(stringResource(R.string.stat_outstanding), money(currency, totals.outstanding), Icons.Filled.AccountBalanceWallet, CoralGradient, Modifier.weight(1f))
                        StatCard(stringResource(R.string.stat_collected), money(currency, totals.collected), Icons.Filled.Paid, GreenGradient, Modifier.weight(1f))
                    }
                    if (isStaff) SearchField(query, { vm.query.value = it }, stringResource(R.string.search_fines_hint), Modifier.padding(horizontal = 16.dp))
                    FilterChips(listOf("" to stringResource(R.string.all), "unpaid" to stringResource(R.string.fines_unpaid), "paid" to stringResource(R.string.fines_paid)), status, { vm.status.value = it })
                }
            }) { f ->
            AppCard(Modifier.fillMaxWidth()) {
                Text(f.bookTitle, style = MaterialTheme.typography.titleMedium)
                if (isStaff) Text("${f.memberName} · ${f.memberCode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.fine_amount_line, f.overdueDays.toString(), money(currency, f.dailyRate), money(currency, f.amount)), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        StatusChip(when (f.status) { "paid" -> stringResource(R.string.fine_status_paid); "partial" -> stringResource(R.string.fine_status_partial); else -> stringResource(R.string.fine_status_unpaid) }, statusColor(f.status))
                        Text(stringResource(R.string.fine_balance, money(currency, f.balance)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (isStaff && f.balance > 0) FilledTonalButton(onClick = { paying = f }) { Text(stringResource(R.string.record_payment)) }
                    else if (!isStaff && f.balance > 0) FilledTonalButton(onClick = { vm.startPayment(f) }) { Text(stringResource(R.string.pay_online)) }
                }
            }
        }
    }

    paying?.let { f ->
        var amount by remember(f.id) { mutableStateOf(String.format(java.util.Locale.US, "%.2f", f.balance)) }
        var method by remember(f.id) { mutableIntStateOf(1) }
        val methods = listOf(1 to "cash", 2 to "card", 3 to "mobile")
        AlertDialog(
            onDismissRequest = { paying = null }, title = { Text(stringResource(R.string.record_payment)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(f.bookTitle)
                    AppTextField(amount, { amount = it }, stringResource(R.string.payment_amount), keyboardType = KeyboardType.Decimal)
                    DropdownField(stringResource(R.string.payment_method), methods, method, { method = it })
                }
            },
            confirmButton = { TextButton(onClick = { vm.pay(f, amount, methods.first { it.first == method }.second) { paying = null } }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { paying = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}