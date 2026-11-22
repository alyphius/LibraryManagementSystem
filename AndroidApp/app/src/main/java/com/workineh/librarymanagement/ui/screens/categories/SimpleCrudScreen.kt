package com.workineh.librarymanagement.ui.screens.categories

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.VibrantBlue
import com.workineh.librarymanagement.viewmodel.EntityKind
import com.workineh.librarymanagement.viewmodel.SimpleCrudViewModel
import com.workineh.librarymanagement.viewmodel.SimpleItem
import com.workineh.librarymanagement.viewmodel.appVm

/** One reusable screen for categories, authors and publishers (list, search, add, edit, delete). */
@Composable
fun SimpleCrudScreen(container: AppContainer, kind: EntityKind, icon: ImageVector, onBack: () -> Unit) {
    val vm = appVm(kind.name) { SimpleCrudViewModel(container, kind) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SimpleItem?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SimpleItem?>(null) }
    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(stringResource(kind.title), onBack, host, floatingActionButton = { Fab({ vm.clearErrors(); creating = true }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            SearchField(query, { vm.query.value = it }, stringResource(R.string.action_search), Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp))
            when {
                ui.loading -> LoadingBox()
                ui.error != null -> ErrorState(ui.error!!, vm::load)
                ui.items.isEmpty() -> EmptyState(icon, stringResource(R.string.empty_items_title), stringResource(R.string.empty_items_sub))
                else -> LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ui.items, key = { it.id }) { item ->
                        AppCard(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    if (item.subtitle.isNotBlank()) Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    StatusChip(stringResource(R.string.books_count, item.count), VibrantBlue, Modifier.padding(top = 4.dp))
                                }
                                IconButton(onClick = { vm.clearErrors(); editing = item }) { Icon(Icons.Filled.Edit, stringResource(R.string.action_edit)) }
                                IconButton(onClick = { deleting = item }) { Icon(Icons.Filled.Delete, stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val item = editing
        val values = remember(item) { mutableStateMapOf<String, String>().also { m -> kind.fields.forEach { m[it.key] = item?.values?.get(it.key).orEmpty() } } }
        AlertDialog(
            onDismissRequest = { creating = false; editing = null },
            title = { Text(stringResource(if (item == null) R.string.action_add else R.string.action_edit) + " · " + stringResource(kind.title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    kind.fields.forEach { f ->
                        AppTextField(values[f.key].orEmpty(), { values[f.key] = it }, stringResource(f.label), error = ui.errors[f.key], singleLine = !f.multiline, minLines = if (f.multiline) 3 else 1)
                    }
                }
            },
            confirmButton = { TextButton(enabled = !ui.saving, onClick = { vm.save(item?.id ?: 0, values.toMap()) { creating = false; editing = null } }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { creating = false; editing = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    deleting?.let { d ->
        ConfirmDialog(stringResource(R.string.confirm_delete_title), d.title + "\n" + stringResource(R.string.confirm_delete_text), stringResource(R.string.action_delete),
            { vm.delete(d.id); deleting = null }, { deleting = null }, danger = true)
    }
}
