package com.workineh.librarymanagement.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.workineh.librarymanagement.viewmodel.PagedUi

/** Loading / error / empty / list states plus "load more" when the user scrolls near the end. */
@Composable
fun <T> PagedColumn(
    ui: PagedUi<T>, onRetry: () -> Unit, onLoadMore: () -> Unit, empty: @Composable () -> Unit, modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null, row: @Composable (T) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState, ui.items.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }.collect { last ->
            if (ui.items.isNotEmpty() && last >= ui.items.size - 3) onLoadMore()
        }
    }
    Column(modifier.fillMaxSize()) {
        header?.invoke()
        when {
            ui.loading -> LoadingBox()
            ui.error != null -> ErrorState(ui.error, onRetry)
            ui.items.isEmpty() -> empty()
            else -> LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(ui.items) { _, item -> row(item) }
                if (ui.loadingMore) item { Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) } }
            }
        }
    }
}
