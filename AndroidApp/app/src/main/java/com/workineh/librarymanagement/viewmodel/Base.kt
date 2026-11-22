package com.workineh.librarymanagement.viewmodel

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.workineh.librarymanagement.data.model.PageData
import com.workineh.librarymanagement.data.remote.ApiResult
import com.workineh.librarymanagement.di.AppContainer
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiMsg(val text: String, val error: Boolean = false)

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Error(val message: String) : Load<Nothing>
    data class Ready<T>(val data: T) : Load<T>
}

data class PagedUi<T>(
    val items: List<T> = emptyList(), val loading: Boolean = true, val loadingMore: Boolean = false,
    val page: Int = 1, val totalPages: Int = 1, val error: String? = null, val offline: Boolean = false,
)

data class PageResult<T>(val items: List<T>, val totalPages: Int, val offline: Boolean = false)

fun <T> ApiResult<PageData<T>>.toPage(): ApiResult<PageResult<T>> = when (this) {
    is ApiResult.Success -> ApiResult.Success(PageResult(data.items, data.totalPages), message)
    is ApiResult.Error -> this
}

open class BaseVM(protected val container: AppContainer) : ViewModel() {
    private val _msg = MutableStateFlow<UiMsg?>(null)
    val msg: StateFlow<UiMsg?> = _msg.asStateFlow()
    fun clearMsg() { _msg.value = null }
    protected fun ok(text: String) { _msg.value = UiMsg(text) }
    protected fun fail(text: String) { _msg.value = UiMsg(text, true) }
    protected fun str(@StringRes id: Int, vararg args: Any): String = container.context.getString(id, *args)
    protected val lib get() = container.libraryRepository

    /** Debounced search + filter flows trigger [action]; empty text reloads immediately. */
    @OptIn(FlowPreview::class)
    protected fun autoReload(query: Flow<String>, vararg others: Flow<*>, action: () -> Unit) {
        viewModelScope.launch {
            val debounced = query.debounce { if (it.isEmpty()) 0L else 350L }
            val all: List<Flow<Any?>> = listOf<Flow<Any?>>(debounced) + others.toList()
            combine(all) { it.size }.collect { action() }
        }
    }
}

abstract class PagedVM<T>(c: AppContainer) : BaseVM(c) {
    private val _ui = MutableStateFlow(PagedUi<T>())
    val ui: StateFlow<PagedUi<T>> = _ui.asStateFlow()
    private var job: Job? = null

    protected abstract suspend fun fetch(page: Int): ApiResult<PageResult<T>>

    fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            when (val r = fetch(1)) {
                is ApiResult.Success -> _ui.value = PagedUi(r.data.items, false, false, 1, r.data.totalPages, null, r.data.offline)
                is ApiResult.Error -> _ui.update { it.copy(items = emptyList(), loading = false, error = r.message) }
            }
        }
    }

    fun loadMore() {
        val s = _ui.value
        if (s.loading || s.loadingMore || s.page >= s.totalPages) return
        viewModelScope.launch {
            _ui.update { it.copy(loadingMore = true) }
            when (val r = fetch(s.page + 1)) {
                is ApiResult.Success -> _ui.update { it.copy(items = it.items + r.data.items, loadingMore = false, page = s.page + 1, totalPages = r.data.totalPages) }
                is ApiResult.Error -> { _ui.update { it.copy(loadingMore = false) }; fail(r.message) }
            }
        }
    }
}

@Composable
inline fun <reified VM : ViewModel> appVm(key: String? = null, crossinline build: () -> VM): VM =
    viewModel(key = key, factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = build() as T
    })
