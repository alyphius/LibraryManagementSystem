package com.workineh.librarymanagement.viewmodel

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.*
import com.workineh.librarymanagement.data.remote.ApiResult
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.utils.Validators
import com.workineh.librarymanagement.utils.uriToPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

// ------------------------------------------------------------------ auth
data class AuthUi(
    val loading: Boolean = false, val errors: Map<String, String> = emptyMap(),
    val codeSent: Boolean = false, val devCode: String? = null, val done: Boolean = false,
)

class AuthViewModel(c: AppContainer) : BaseVM(c) {

    private val _ui = MutableStateFlow(AuthUi())
    val ui: StateFlow<AuthUi> = _ui.asStateFlow()

    val rememberedEmail = c.session.rememberedEmail

    // Departments used by the registration dropdown.
    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _departmentsLoading = MutableStateFlow(true)
    val departmentsLoading: StateFlow<Boolean> = _departmentsLoading.asStateFlow()

    private val _departmentError = MutableStateFlow<String?>(null)
    val departmentError: StateFlow<String?> = _departmentError.asStateFlow()

    init {
        loadDepartments()
    }

    fun loadDepartments() {
        viewModelScope.launch {
            _departmentsLoading.value = true
            _departmentError.value = null

            when (val result = lib.departments()) {
                is ApiResult.Success -> {
                    _departments.value = result.data
                    _departmentsLoading.value = false
                }

                is ApiResult.Error -> {
                    _departmentError.value = result.message
                    _departmentsLoading.value = false
                }
            }
        }
    }

    fun resetState() { _ui.value = AuthUi() }

    private fun emailError(v: String) = if (v.isBlank()) str(R.string.err_required) else if (!Validators.email(v)) str(R.string.err_email) else null


    fun login(email: String, password: String, remember: Boolean) {
        val errors = buildMap {
            emailError(email)?.let {
                put("email", it)
            }

            if (password.isBlank()) {
                put("password", str(R.string.err_required))
            }
        }

        if (errors.isNotEmpty()) {
            _ui.value = AuthUi(errors = errors)
            return
        }

        viewModelScope.launch {
            _ui.value = AuthUi(loading = true)

            when (
                val result = container.authRepository.login(
                    email,
                    password,
                    remember
                )
            ) {
                is ApiResult.Success -> {

                    // Fetch the logged-in user's latest profile information.
                    when (val profileResult = container.authRepository.me()) {

                        is ApiResult.Success -> {
                            // Save the server profile photo in the shared session.
                            container.session.updateProfilePhoto(
                                profileResult.data.profilePhoto
                            )
                        }

                        is ApiResult.Error -> {
                            // Login is still successful even if profile loading fails.
                            // The Profile screen can load the photo later.
                        }
                    }

                    _ui.value = AuthUi()
                }

                is ApiResult.Error -> {
                    _ui.value = AuthUi(
                        errors = result.errors ?: emptyMap()
                    )
                    fail(result.message)
                }
            }
        }
    }


    fun register(
        name: String,
        email: String,
        studentId: String,
        phone: String,
        password: String,
        confirm: String,
        departmentId: Int?,
        customDepartment: String
    ) {
        val errors = buildMap {
            if (name.isBlank()) {
                put("full_name", str(R.string.err_required))
            }

            emailError(email)?.let {
                put("email", it)
            }

            if (!Validators.password(password)) {
                put("password", str(R.string.err_password_strength))
            }

            if (confirm != password) {
                put("confirm", str(R.string.err_password_match))
            }

            if (departmentId == null && customDepartment.isBlank()) {
                put("department_id", str(R.string.err_required))
            }

            if (customDepartment.length > 120) {
                put("department_name", "Department name must not exceed 120 characters")
            }
        }

        if (errors.isNotEmpty()) {
            _ui.value = AuthUi(errors = errors)
            return
        }

        viewModelScope.launch {
            _ui.value = AuthUi(loading = true)

            val body = buildMap<String, Any?> {
                put("full_name", name.trim())
                put("email", email.trim())
                put("member_code", studentId.trim())
                put("phone", phone.trim())
                put("password", password)

                if (customDepartment.isNotBlank()) {
                    put("department_name", customDepartment.trim())
                } else {
                    put("department_id", departmentId)
                }
            }

            when (val result = container.authRepository.register(body)) {
                is ApiResult.Success -> {
                    _ui.value = AuthUi(done = true)
                    ok(result.message)
                }

                is ApiResult.Error -> {
                    _ui.value = AuthUi(errors = result.errors ?: emptyMap())
                    fail(result.message)
                }
            }
        }
    }

    fun forgot(email: String) {
        emailError(email)?.let { _ui.value = AuthUi(errors = mapOf("email" to it)); return }
        viewModelScope.launch {
            _ui.value = AuthUi(loading = true)
            when (val r = container.authRepository.forgot(email)) {
                is ApiResult.Success -> { _ui.value = AuthUi(codeSent = true, devCode = r.data?.devResetCode); ok(r.message) }
                is ApiResult.Error -> { _ui.value = AuthUi(errors = r.errors ?: emptyMap()); fail(r.message) }
            }
        }
    }

    fun reset(email: String, code: String, password: String) {
        val errors = buildMap {
            if (code.isBlank()) put("code", str(R.string.err_required))
            if (!Validators.password(password)) put("password", str(R.string.err_password_strength))
        }
        if (errors.isNotEmpty()) { _ui.value = _ui.value.copy(errors = errors); return }
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, errors = emptyMap()) }
            when (val r = container.authRepository.reset(email, code, password)) {
                is ApiResult.Success -> { _ui.value = AuthUi(done = true); ok(r.message) }
                is ApiResult.Error -> { _ui.update { it.copy(loading = false, errors = r.errors ?: emptyMap()) }; fail(r.message) }
            }
        }
    }

    fun logout() { viewModelScope.launch { container.authRepository.logout() } }
}

// ------------------------------------------------------------------ dashboard
class DashboardViewModel(c: AppContainer) : BaseVM(c) {
    val state = MutableStateFlow<Load<Dashboard>>(Load.Loading)
    init { load() }
    fun load() {
        viewModelScope.launch {
            state.value = Load.Loading
            state.value = when (val r = lib.dashboard()) {
                is ApiResult.Success -> Load.Ready(r.data)
                is ApiResult.Error -> Load.Error(r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ books
class BooksViewModel(c: AppContainer) : PagedVM<Book>(c) {
    val query = MutableStateFlow("")
    val categoryId = MutableStateFlow(0)
    val categories = MutableStateFlow<List<Category>>(emptyList())

    init {
        viewModelScope.launch { (lib.categories() as? ApiResult.Success<List<Category>>)?.let { categories.value = it.data } }
        autoReload(query, categoryId) { reload() }
    }

    override suspend fun fetch(page: Int): ApiResult<PageResult<Book>> =
        when (val r = container.bookRepository.list(query.value.trim(), categoryId.value, page)) {
            is ApiResult.Success -> ApiResult.Success(PageResult(r.data.items, r.data.totalPages, r.data.fromCache), r.message)
            is ApiResult.Error -> r
        }
}

class BookDetailViewModel(c: AppContainer, private val id: Int) : BaseVM(c) {
    val book = MutableStateFlow<Load<Book>>(Load.Loading)
    val deleted = MutableStateFlow(false)
    val downloading = MutableStateFlow(false)
    val fileToOpen = MutableStateFlow<File?>(null)

    init { load() }

    fun load() {
        viewModelScope.launch {
            book.value = Load.Loading
            book.value = when (val r = container.bookRepository.get(id)) {
                is ApiResult.Success -> Load.Ready(r.data)
                is ApiResult.Error -> Load.Error(r.message)
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            when (val r = container.bookRepository.delete(id)) {
                is ApiResult.Success -> { ok(str(R.string.book_deleted)); deleted.value = true }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }

    fun openFile(fileName: String) {
        viewModelScope.launch {
            downloading.value = true
            when (val r = container.bookRepository.download(id, fileName, container.context.cacheDir)) {
                is ApiResult.Success -> fileToOpen.value = r.data
                is ApiResult.Error -> fail(r.message)
            }
            downloading.value = false
        }
    }

    fun fileHandled() { fileToOpen.value = null }
}

data class BookFields(
    val title: String,
    val isbn: String,
    val year: String,
    val edition: String,
    val description: String,
    val copies: String,
    val categoryId: Int,
    val publisherId: Int,
    val authorIds: Set<Int>,
    val newAuthorName: String = "",
    val newPublisherName: String = "",
    val addOtherAuthor: Boolean = false
)
data class BookFormUi(
    val loading: Boolean = true, val saving: Boolean = false, val categories: List<Category> = emptyList(),
    val publishers: List<Publisher> = emptyList(), val authors: List<Author> = emptyList(), val book: Book? = null,
    val errors: Map<String, String> = emptyMap(), val saved: Boolean = false, val loadError: String? = null,
)

class BookFormViewModel(c: AppContainer, private val id: Int) : BaseVM(c) {
    private val _ui = MutableStateFlow(BookFormUi())
    val ui: StateFlow<BookFormUi> = _ui.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, loadError = null) }
            val cats = lib.categories(); val pubs = lib.publishers(); val auths = lib.authors()
            val book = if (id > 0) container.bookRepository.get(id) else null
            val err = listOf(cats, pubs, auths, book).filterIsInstance<ApiResult.Error>().firstOrNull()
            if (err != null) { _ui.update { it.copy(loading = false, loadError = err.message) }; return@launch }
            _ui.update {
                it.copy(
                    loading = false,
                    categories = (cats as ApiResult.Success<List<Category>>).data, publishers = (pubs as ApiResult.Success<List<Publisher>>).data, authors = (auths as ApiResult.Success<List<Author>>).data,
                    book = (book as? ApiResult.Success<Book>)?.data,
                )
            }
        }
    }

    fun save(f: BookFields, coverUri: Uri?, fileUri: Uri?) {

        val errors = buildMap {
            if (f.title.isBlank()) {
                put("title", str(R.string.err_required))
            }

            if (!Validators.isbn(f.isbn)) {
                put("isbn", str(R.string.err_isbn))
            }

            if (!Validators.year(f.year)) {
                put("publication_year", str(R.string.err_year))
            }

            if ((f.copies.toIntOrNull() ?: 0) < 1) {
                put("total_copies", str(R.string.err_copies))
            }

            if (f.categoryId == 0) {
                put("category_id", str(R.string.err_required))
            }

            if (f.publisherId == -1 && f.newPublisherName.isBlank()) {
                put("publisher", "Please enter a publisher name")
            }

            if (f.addOtherAuthor && f.newAuthorName.isBlank()) {
                put("author", "Please enter an author name")
            }
        }

        if (errors.isNotEmpty()) {
            _ui.update { it.copy(errors = errors) }
            return
        }

        viewModelScope.launch {

            _ui.update {
                it.copy(saving = true, errors = emptyMap())
            }

            // 1. Create a new publisher when Other is selected.
            var finalPublisherId: Int? = f.publisherId.takeIf { it > 0 }

            if (f.publisherId == -1) {

                when (
                    val result = lib.savePublisher(
                        0,
                        mapOf("name" to f.newPublisherName.trim())
                    )
                ) {
                    is ApiResult.Error -> {
                        _ui.update {
                            it.copy(saving = false)
                        }
                        fail(result.message)
                        return@launch
                    }

                    is ApiResult.Success -> {
                        finalPublisherId = result.data.id
                    }
                }
            }

            // 2. Create a new author when Other is selected.
            val finalAuthorIds = f.authorIds.toMutableSet()

            if (f.addOtherAuthor) {

                when (
                    val result = lib.saveAuthor(
                        0,
                        mapOf("name" to f.newAuthorName.trim())
                    )
                ) {
                    is ApiResult.Error -> {
                        _ui.update {
                            it.copy(saving = false)
                        }
                        fail(result.message)
                        return@launch
                    }

                    is ApiResult.Success -> {
                        finalAuthorIds.add(result.data.id)
                    }
                }
            }

            // 3. Prepare the book information.
            val body = mapOf(
                "title" to f.title.trim(),
                "isbn" to f.isbn.trim(),
                "publication_year" to f.year.trim(),
                "edition" to f.edition.trim(),
                "description" to f.description.trim(),
                "total_copies" to f.copies.trim(),
                "category_id" to f.categoryId,
                "publisher_id" to finalPublisherId,
                "author_ids" to finalAuthorIds.toList()
            )

            // 4. Save the book.
            when (val result = container.bookRepository.save(id, body)) {

                is ApiResult.Error -> {
                    _ui.update {
                        it.copy(
                            saving = false,
                            errors = result.errors ?: emptyMap()
                        )
                    }

                    fail(result.message)
                }

                is ApiResult.Success -> {

                    val bookId = result.data.id
                    var problem: String? = null

                    // 5. Upload cover.
                    coverUri?.let { uri ->

                        uriToPart(container.context, uri)?.let { part ->

                            (
                                    container.bookRepository.uploadCover(
                                        bookId,
                                        part
                                    ) as? ApiResult.Error
                                    )?.let { error ->
                                    problem = error.message
                                }
                        }
                    }

                    // 6. Upload book file.
                    fileUri?.let { uri ->

                        uriToPart(container.context, uri)?.let { part ->

                            (
                                    container.bookRepository.uploadFile(
                                        bookId,
                                        part
                                    ) as? ApiResult.Error
                                    )?.let { error ->
                                    problem = error.message
                                }
                        }
                    }

                    _ui.update {
                        it.copy(
                            saving = false,
                            saved = true
                        )
                    }

                    if (problem != null) {
                        fail(str(R.string.book_saved) + ": " + problem)
                    } else {
                        ok(str(R.string.book_saved))
                    }
                }
            }
        }
    }
}