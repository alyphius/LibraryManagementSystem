package com.workineh.librarymanagement.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.ChartPoint
import com.workineh.librarymanagement.data.model.ReportSummary
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.Load
import com.workineh.librarymanagement.viewmodel.ReportsViewModel
import com.workineh.librarymanagement.viewmodel.appVm

@Composable
fun ReportsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = appVm { ReportsViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val from by vm.from.collectAsStateWithLifecycle()
    val to by vm.to.collectAsStateWithLifecycle()
    val cat by vm.categoryId.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(stringResource(R.string.title_reports), onBack, host) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField(stringResource(R.string.report_from), from, { vm.from.value = it }, Modifier.weight(1f))
                    DateField(stringResource(R.string.report_to), to, { vm.to.value = it }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                DropdownField(stringResource(R.string.report_category), cats.map { it.id to it.name }, cat, { vm.categoryId.value = it }, allowNone = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = vm::clear, Modifier.weight(1f)) { Text(stringResource(R.string.report_clear)) }
                    GradientButton(stringResource(R.string.report_apply), vm::load, Modifier.weight(2f), icon = Icons.Filled.FilterAlt)
                }
            }
            when (val s = state) {
                is Load.Loading -> Box(Modifier.fillMaxWidth().height(200.dp)) { LoadingBox() }
                is Load.Error -> ErrorState(s.message, vm::load)
                is Load.Ready -> ReportBody(s.data)
            }
        }
    }
}

@Composable
private fun ReportBody(r: ReportSummary) {
    val cur = stringResource(R.string.currency)
    @Composable fun row(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
    }
    row({ StatCard(stringResource(R.string.stat_total_books), "${r.totalTitles} / ${r.totalCopies}", Icons.Filled.LibraryBooks, PurpleBlueGradient, it) },
        { StatCard(stringResource(R.string.stat_available), r.availableCopies.toString(), Icons.Filled.CheckCircle, GreenGradient, it) })
    row({ StatCard(stringResource(R.string.stat_borrowed), r.borrowedCopies.toString(), Icons.Filled.SwapHoriz, BluePinkGradient, it) },
        { StatCard(stringResource(R.string.stat_overdue), r.overdueBooks.toString(), Icons.Filled.Warning, CoralGradient, it) })
    row({ StatCard(stringResource(R.string.stat_members), r.registeredMembers.toString(), Icons.Filled.Groups, AmberGradient, it) },
        { StatCard(stringResource(R.string.report_activities), r.borrowingActivities.toString(), Icons.Filled.Timeline, PurpleBlueGradient, it) })
    row({ StatCard(stringResource(R.string.report_returned), r.returnedBooks.toString(), Icons.Filled.AssignmentReturn, GreenGradient, it) },
        { StatCard(stringResource(R.string.report_unpaid), money(cur, r.unpaidFines), Icons.Filled.AccountBalanceWallet, CoralGradient, it) })
    StatCard(stringResource(R.string.report_collected), money(cur, r.collectedFines), Icons.Filled.Paid, GreenGradient, Modifier.fillMaxWidth())

    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.report_by_category), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        HorizontalBars(r.byCategory)
    }
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.report_by_day), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ColumnBars(r.byDay)
    }
}

private val barBrushes = listOf(PurpleBlueGradient, BluePinkGradient, GreenGradient, AmberGradient, CoralGradient)

@Composable
private fun HorizontalBars(points: List<ChartPoint>) {
    val max = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    if (points.all { it.value == 0.0 }) { Text(stringResource(R.string.report_no_data), color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        points.forEachIndexed { i, p ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(p.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(p.value.toInt().toString(), style = MaterialTheme.typography.labelLarge)
                }
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth((p.value / max).toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(barBrushes[i % barBrushes.size]))
                }
            }
        }
    }
}

@Composable
private fun ColumnBars(points: List<ChartPoint>) {
    if (points.isEmpty()) { Text(stringResource(R.string.report_no_data), color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    val max = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    Row(Modifier.fillMaxWidth().horizontalScrollSafe(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        points.forEachIndexed { i, p ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(p.value.toInt().toString(), style = MaterialTheme.typography.bodySmall)
                Box(Modifier.width(18.dp).height((110 * (p.value / max)).dp.coerceAtLeast(6.dp)).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(barBrushes[i % barBrushes.size]))
                Text(p.label.takeLast(5), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
    }
}

private fun Modifier.horizontalScrollSafe(): Modifier = this
