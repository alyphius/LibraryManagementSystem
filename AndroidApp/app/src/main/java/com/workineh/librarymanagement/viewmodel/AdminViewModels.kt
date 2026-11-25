package com.workineh.librarymanagement.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.viewModelScope
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.*
import com.workineh.librarymanagement.data.remote.ApiResult
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.utils.Dates
import com.workineh.librarymanagement.utils.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.net.Uri
import com.workineh.librarymanagement.utils.uriToPart

// ------------------------------------------------------------------ categories / authors / publishers (one generic CRUD)
data class FieldSpec(val key: String, @StringRes val label: Int, val required: Boolean = false, val multiline: Boolean = false)

enum class EntityKind(@StringRes val title: Int, val fields: List<FieldSpec>) {
    CATEGORY(R.string.title_categories, listOf(FieldSpec("name", R.string.name, true), FieldSpec("description", R.string.description, multiline = true))),
    AUTHOR(R.string.title_authors, listOf(FieldSpec("name", R.string.name, true), FieldSpec("bio", R.string.biography, multiline = true))),
    PUBLISHER(R.string.title_publishers, listOf(FieldSpec("name", R.string.name, true), FieldSpec("address", R.string.address), FieldSpec("phone", R.string.phone), FieldSpec("email", R.string.email))),
}

data class SimpleItem(val id: Int, val title: String, val subtitle: String, val count: Int, val values: Map<String, String>)

data class SimpleUi(val loading: Boolean = true, val items: List<SimpleItem> = emptyList(), val error: String? = null, val saving: Boolean = false, val errors: Map<String, String> = emptyMap())

class SimpleCrudViewModel(c: AppContainer, private val kind: EntityKind) : BaseVM(c) {
    private val _ui = MutableStateFlow(SimpleUi())
    val ui: StateFlow<SimpleUi> = _ui.asStateFlow()
    val query = MutableStateFlow("")

    init { autoReload(query) { load() } }

    fun clearErrors() { _ui.update { it.copy(errors = emptyMap()) } }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            val q = query.value.trim()
            val r: ApiResult<List<SimpleItem>> = when (kind) {
                EntityKind.CATEGORY -> lib.categories(q).mapList { SimpleItem(it.id, it.name, it.description.orEmpty(), it.bookCount, mapOf("name" to it.name, "description" to it.description.orEmpty())) }
                EntityKind.AUTHOR -> lib.authors(q).mapList { SimpleItem(it.id, it.name, it.bio.orEmpty(), it.bookCount, mapOf("name" to it.name, "bio" to it.bio.orEmpty())) }
                EntityKind.PUBLISHER -> lib.publishers(q).mapList {
                    SimpleItem(it.id, it.name, listOfNotNull(it.address, it.phone, it.email).filter { s -> s.isNotBlank() }.joinToString(" · "), it.bookCount,
                        mapOf("name" to it.name, "address" to it.address.orEmpty(), "phone" to it.phone.orEmpty(), "email" to it.email.orEmpty()))
                }
            }
            when (r) {
                is ApiResult.Success -> _ui.update { it.copy(loading = false, items = r.data) }
                is ApiResult.Error -> _ui.update { it.copy(loading = false, error = r.message, items = emptyList()) }
            }
        }
    }

    private fun <T> ApiResult<List<T>>.mapList(f: (T) -> SimpleItem): ApiResult<List<SimpleItem>> = when (this) {
        is ApiResult.Success -> ApiResult.Success(data.map(f), message)
        is ApiResult.Error -> this
    }

    fun save(id: Int, values: Map<String, String>, onSuccess: () -> Unit) {
        val errors = kind.fields.filter { it.required && values[it.key].isNullOrBlank() }.associate { it.key to str(R.string.err_required) }.toMutableMap()
        if (kind == EntityKind.PUBLISHER && !values["email"].isNullOrBlank() && !Validators.email(values["email"]!!)) errors["email"] = str(R.string.err_email)
        if (errors.isNotEmpty()) { _ui.update { it.copy(errors = errors) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, errors = emptyMap()) }
            val body: Map<String, Any?> = values
            val r: ApiResult<Any?> = when (kind) {
                EntityKind.CATEGORY -> lib.saveCategory(id, body)
                EntityKind.AUTHOR -> lib.saveAuthor(id, body)
                EntityKind.PUBLISHER -> lib.savePublisher(id, body)
            }
            when (r) {
                is ApiResult.Success -> { _ui.update { it.copy(saving = false) }; ok(str(R.string.saved)); onSuccess(); load() }
                is ApiResult.Error -> { _ui.update { it.copy(saving = false, errors = r.errors ?: emptyMap()) }; fail(r.message) }
            }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            val r: ApiResult<Any?> = when (kind) {
                EntityKind.CATEGORY -> lib.deleteCategory(id)
                EntityKind.AUTHOR -> lib.deleteAuthor(id)
                EntityKind.PUBLISHER -> lib.deletePublisher(id)
            }
            when (r) {
                is ApiResult.Success -> { ok(str(R.string.deleted)); load() }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ members
class MembersViewModel(c: AppContainer) : PagedVM<Member>(c) {
    val query = MutableStateFlow("")
    val status = MutableStateFlow("")
    init { autoReload(query, status) { reload() } }
    override suspend fun fetch(page: Int) = lib.members(query.value.trim(), status.value, page).toPage()

    fun delete(id: Int) {
        viewModelScope.launch {
            when (val r = lib.deleteMember(id)) {
                is ApiResult.Success -> { ok(str(R.string.deleted)); reload() }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }
}

data class MemberFields(val code: String, val name: String, val email: String, val phone: String, val address: String, val departmentId: Int, val status: String, val password: String)
data class MemberFormUi(val loading: Boolean = true, val saving: Boolean = false, val departments: List<Department> = emptyList(), val member: Member? = null, val errors: Map<String, String> = emptyMap(), val saved: Boolean = false, val loadError: String? = null)

class MemberFormViewModel(c: AppContainer, private val id: Int) : BaseVM(c) {
    private val _ui = MutableStateFlow(MemberFormUi())
    val ui: StateFlow<MemberFormUi> = _ui.asStateFlow()
    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, loadError = null) }
            val d = lib.departments()
            val m = if (id > 0) lib.member(id) else null
            val err = listOf(d, m).filterIsInstance<ApiResult.Error>().firstOrNull()
            if (err != null) { _ui.update { it.copy(loading = false, loadError = err.message) }; return@launch }
            _ui.update { it.copy(loading = false, departments = (d as ApiResult.Success<List<Department>>).data, member = (m as? ApiResult.Success<Member>)?.data) }
        }
    }

    fun save(f: MemberFields) {
        val errors = buildMap {
            if (f.code.isBlank()) put("member_code", str(R.string.err_required))
            if (f.name.isBlank()) put("full_name", str(R.string.err_required))
            if (!Validators.email(f.email)) put("email", str(R.string.err_email))
            if (id == 0 && !Validators.password(f.password)) put("password", str(R.string.err_password_strength))
            if (id > 0 && f.password.isNotEmpty() && !Validators.password(f.password)) put("password", str(R.string.err_password_strength))
        }
        if (errors.isNotEmpty()) { _ui.update { it.copy(errors = errors) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, errors = emptyMap()) }
            val body = mapOf(
                "member_code" to f.code.trim(), "full_name" to f.name.trim(), "email" to f.email.trim(), "phone" to f.phone.trim(), "address" to f.address.trim(),
                "department_id" to f.departmentId.takeIf { it > 0 }, "status" to f.status, "password" to f.password.ifEmpty { null },
            )
            when (val r = lib.saveMember(id, body)) {
                is ApiResult.Success -> { _ui.update { it.copy(saving = false, saved = true) }; ok(str(R.string.saved)) }
                is ApiResult.Error -> { _ui.update { it.copy(saving = false, errors = r.errors ?: emptyMap()) }; fail(r.message) }
            }
        }
    }
}

// ------------------------------------------------------------------ borrowing / returns / history
class BorrowingListViewModel(c: AppContainer, private val memberId: Int, defaultStatus: String) : PagedVM<Borrowing>(c) {
    val query = MutableStateFlow("")
    val status = MutableStateFlow(defaultStatus)
    val returnResult = MutableStateFlow<ReturnResult?>(null)
    init { autoReload(query, status) { reload() } }
    override suspend fun fetch(page: Int) = lib.borrowings(status.value, query.value.trim(), memberId, page).toPage()

    fun returnBook(id: Int) {
        viewModelScope.launch {
            when (val r = lib.returnBook(id)) {
                is ApiResult.Success -> { returnResult.value = r.data; ok(r.message); reload() }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }
    fun dismissResult() { returnResult.value = null }
}

data class IssueUi(
    val members: List<Member> = emptyList(), val books: List<Book> = emptyList(), val member: Member? = null, val book: Book? = null,
    val dueDate: String = Dates.plusDays(14), val errors: Map<String, String> = emptyMap(), val saving: Boolean = false, val done: Boolean = false,
)

class IssueViewModel(c: AppContainer) : BaseVM(c) {
    private val _ui = MutableStateFlow(IssueUi())
    val ui: StateFlow<IssueUi> = _ui.asStateFlow()

    init {
        searchMembers(""); searchBooks("")
        viewModelScope.launch { (lib.settings() as? ApiResult.Success<AppSettings>)?.let { s -> s.data.loanDays.toIntOrNull()?.let { d -> _ui.update { it.copy(dueDate = Dates.plusDays(d)) } } } }
    }

    fun searchMembers(q: String) { viewModelScope.launch { (lib.members(q, "active", 1) as? ApiResult.Success<PageData<Member>>)?.let { r -> _ui.update { it.copy(members = r.data.items) } } } }
    fun searchBooks(q: String) { viewModelScope.launch { (container.bookRepository.list(q, 0, 1, true) as? ApiResult.Success<com.workineh.librarymanagement.data.repository.BookPage>)?.let { r -> _ui.update { it.copy(books = r.data.items.filter { b -> b.availableCopies > 0 }) } } } }
    fun pickMember(m: Member) { _ui.update { it.copy(member = m, errors = it.errors - "member") } }
    fun pickBook(b: Book) { _ui.update { it.copy(book = b, errors = it.errors - "book") } }
    fun setDue(d: String) { _ui.update { it.copy(dueDate = d, errors = it.errors - "due_date") } }

    fun submit(notes: String) {
        val s = _ui.value
        val errors = buildMap {
            if (s.member == null) put("member", str(R.string.select_member))
            if (s.book == null) put("book", str(R.string.select_book))
            if (s.dueDate <= Dates.today()) put("due_date", str(R.string.err_date_future))
        }
        if (errors.isNotEmpty()) { _ui.update { it.copy(errors = errors) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true) }
            when (val r = lib.issue(s.book!!.id, s.member!!.id, s.dueDate, notes)) {
                is ApiResult.Success -> { _ui.update { it.copy(saving = false, done = true) }; ok(str(R.string.issue_success)) }
                is ApiResult.Error -> { _ui.update { it.copy(saving = false, errors = r.errors ?: emptyMap()) }; fail(r.message); searchBooks("") }
            }
        }
    }
}

// ------------------------------------------------------------------ fines
data class FinesTotals(val outstanding: Double = 0.0, val collected: Double = 0.0)

class FinesViewModel(c: AppContainer) : PagedVM<Fine>(c) {
    val query = MutableStateFlow("")
    val status = MutableStateFlow("unpaid")
    val totals = MutableStateFlow(FinesTotals())
    init { autoReload(query, status) { reload() } }

    override suspend fun fetch(page: Int): ApiResult<PageResult<Fine>> =
        when (val r = lib.fines(status.value, query.value.trim(), page)) {
            is ApiResult.Success -> { totals.value = FinesTotals(r.data.outstanding, r.data.collected); ApiResult.Success(PageResult(r.data.items, r.data.totalPages), r.message) }
            is ApiResult.Error -> r
        }

    // ---- online payment (members): open the provider checkout in the browser, verify when the user comes back
    val checkoutUrl = MutableStateFlow<String?>(null)
    private var pendingRef: String? = null

    fun startPayment(fine: Fine) {
        viewModelScope.launch {
            when (val r = lib.initiatePayment(fine.id, fine.balance)) {
                is ApiResult.Success -> { pendingRef = r.data.txRef; checkoutUrl.value = r.data.checkoutUrl; ok(str(R.string.payment_started)) }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }

    fun urlOpened() { checkoutUrl.value = null }

    fun checkPending() {
        val ref = pendingRef ?: return
        viewModelScope.launch {
            when (val r = lib.verifyPayment(ref)) {
                is ApiResult.Success -> when (r.data.status) {
                    "success" -> { pendingRef = null; ok(str(R.string.payment_success)); reload() }
                    "failed" -> { pendingRef = null; fail(str(R.string.payment_failed)) }
                    else -> {}
                }
                is ApiResult.Error -> {}
            }
        }
    }

    fun pay(fine: Fine, amountText: String, method: String, onSuccess: () -> Unit) {
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) { fail(str(R.string.err_amount)); return }
        viewModelScope.launch {
            when (val r = lib.payFine(fine.id, amount, method)) {
                is ApiResult.Success -> { ok(r.message); onSuccess(); reload() }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ reports
class ReportsViewModel(c: AppContainer) : BaseVM(c) {
    val from = MutableStateFlow("")
    val to = MutableStateFlow("")
    val categoryId = MutableStateFlow(0)
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val state = MutableStateFlow<Load<ReportSummary>>(Load.Loading)

    init {
        viewModelScope.launch { (lib.categories() as? ApiResult.Success<List<Category>>)?.let { categories.value = it.data } }
        load()
    }

    fun clear() { from.value = ""; to.value = ""; categoryId.value = 0; load() }

    fun load() {
        viewModelScope.launch {
            state.value = Load.Loading
            state.value = when (val r = lib.report(from.value, to.value, categoryId.value)) {
                is ApiResult.Success -> Load.Ready(r.data)
                is ApiResult.Error -> Load.Error(r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ profile / staff / settings
data class ProfileUi(val loading: Boolean = true, val profile: UserProfile? = null, val departments: List<Department> = emptyList(), val saving: Boolean = false, val errors: Map<String, String> = emptyMap(), val error: String? = null, val passwordChanged: Boolean = false)

class ProfileViewModel(c: AppContainer) : BaseVM(c) {
    private val _ui = MutableStateFlow(ProfileUi())
    val ui: StateFlow<ProfileUi> = _ui.asStateFlow()
    val theme = c.session.themeMode
    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            when (val r = container.authRepository.me()) {
                is ApiResult.Success -> {
                    val d = (lib.departments() as? ApiResult.Success<List<Department>>)?.data.orEmpty()
                    _ui.update { it.copy(loading = false, profile = r.data, departments = d) }
                }
                is ApiResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun setTheme(mode: String) { viewModelScope.launch { container.session.setTheme(mode) } }

    fun save(
        name: String,
        phone: String,
        address: String,
        departmentId: Int,
        newDepartmentName: String = ""
    ) {
        if (name.isBlank()) {
            _ui.update {
                it.copy(errors = mapOf("full_name" to str(R.string.err_required)))
            }
            return
        }

        if (departmentId == -1 && newDepartmentName.isBlank()) {
            fail("your department")
            return
        }

        viewModelScope.launch {
            _ui.update {
                it.copy(saving = true, errors = emptyMap())
            }

            var finalDepartmentId = departmentId

            // Create a department if Other was selected.
            if (departmentId == -1) {
                val departmentName = newDepartmentName.trim()

                when (val result = lib.createDepartment(departmentName)) {
                    is ApiResult.Success -> {
                        val departments = result.data

                        _ui.update {
                            it.copy(departments = departments)
                        }

                        finalDepartmentId = departments.firstOrNull {
                            it.name.equals(departmentName, ignoreCase = true)
                        }?.id ?: 0
                    }

                    is ApiResult.Error -> {
                        // If it already exists, refresh and reuse it.
                        val refreshed = lib.departments()

                        if (refreshed is ApiResult.Success) {
                            val departments = refreshed.data

                            _ui.update {
                                it.copy(departments = departments)
                            }

                            finalDepartmentId = departments.firstOrNull {
                                it.name.equals(departmentName, ignoreCase = true)
                            }?.id ?: 0
                        } else {
                            _ui.update { it.copy(saving = false) }
                            fail(result.message)
                            return@launch
                        }
                    }
                }

                if (finalDepartmentId <= 0) {
                    _ui.update { it.copy(saving = false) }
                    fail("Could not find the saved department")
                    return@launch
                }
            }

            val body = mapOf(
                "full_name" to name.trim(),
                "phone" to phone.trim(),
                "address" to address.trim(),
                "department_id" to finalDepartmentId.takeIf { it > 0 }
            )

            when (val result = container.authRepository.updateProfile(body)) {
                is ApiResult.Success -> {
                    _ui.update {
                        it.copy(
                            saving = false,
                            profile = result.data
                        )
                    }
                    ok(str(R.string.profile_saved))
                }

                is ApiResult.Error -> {
                    _ui.update {
                        it.copy(
                            saving = false,
                            errors = result.errors ?: emptyMap()
                        )
                    }
                    fail(result.message)
                }
            }
        }
    }
    fun uploadProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    saving = true,
                    errors = emptyMap(),
                    error = null
                )
            }

            val filePart = uriToPart(container.context, uri)

            if (filePart == null) {
                _ui.update { it.copy(saving = false) }
                fail("Unable to read the selected photo")
                return@launch
            }

            when (val result = container.authRepository.uploadProfilePhoto(filePart)) {
                is ApiResult.Success -> {
                    // Save the uploaded photo in the login session.
                    container.session.updateProfilePhoto(
                        result.data.profilePhoto
                    )

                    _ui.update {
                        it.copy(
                            saving = false,
                            profile = result.data
                        )
                    }

                    ok("Profile photo updated successfully")
                }

                is ApiResult.Error -> {
                    _ui.update {
                        it.copy(saving = false)
                    }

                    fail(result.message)
                }
            }
        }
    }
    fun changePassword(current: String, new: String, confirm: String) {
        val errors = buildMap {
            if (current.isBlank()) put("current_password", str(R.string.err_required))
            if (!Validators.password(new)) put("new_password", str(R.string.err_password_strength))
            if (confirm != new) put("confirm", str(R.string.err_password_match))
        }
        if (errors.isNotEmpty()) { _ui.update { it.copy(errors = errors) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, errors = emptyMap()) }
            when (val r = container.authRepository.changePassword(current, new)) {
                is ApiResult.Success -> { ok(str(R.string.password_changed)); container.authRepository.logout() }   // server revoked all tokens
                is ApiResult.Error -> { _ui.update { it.copy(saving = false, errors = r.errors ?: emptyMap()) }; fail(r.message) }
            }
        }
    }

    fun logout() { viewModelScope.launch { container.authRepository.logout() } }
}

data class StaffFields(val name: String, val email: String, val phone: String, val role: String, val status: String, val password: String)
data class StaffUi(val loading: Boolean = true, val items: List<UserProfile> = emptyList(), val error: String? = null, val saving: Boolean = false, val errors: Map<String, String> = emptyMap())

class StaffViewModel(c: AppContainer) : BaseVM(c) {
    private val _ui = MutableStateFlow(StaffUi())
    val ui: StateFlow<StaffUi> = _ui.asStateFlow()
    init { load() }

    fun clearErrors() { _ui.update { it.copy(errors = emptyMap()) } }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            when (val r = lib.staff()) {
                is ApiResult.Success -> _ui.update { it.copy(loading = false, items = r.data) }
                is ApiResult.Error -> _ui.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun save(id: Int, f: StaffFields, onSuccess: () -> Unit) {
        val errors = buildMap {
            if (f.name.isBlank()) put("full_name", str(R.string.err_required))
            if (!Validators.email(f.email)) put("email", str(R.string.err_email))
            if ((id == 0 || f.password.isNotEmpty()) && !Validators.password(f.password)) put("password", str(R.string.err_password_strength))
        }
        if (errors.isNotEmpty()) { _ui.update { it.copy(errors = errors) }; return }
        viewModelScope.launch {
            _ui.update { it.copy(saving = true, errors = emptyMap()) }
            val body = mapOf("full_name" to f.name.trim(), "email" to f.email.trim(), "phone" to f.phone.trim(), "role" to f.role, "status" to f.status, "password" to f.password.ifEmpty { null })
            when (val r = lib.saveStaff(id, body)) {
                is ApiResult.Success -> { _ui.update { it.copy(saving = false) }; ok(str(R.string.saved)); onSuccess(); load() }
                is ApiResult.Error -> { _ui.update { it.copy(saving = false, errors = r.errors ?: emptyMap()) }; fail(r.message) }
            }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            when (val r = lib.deleteStaff(id)) {
                is ApiResult.Success -> { ok(str(R.string.deleted)); load() }
                is ApiResult.Error -> fail(r.message)
            }
        }
    }
}

class SettingsViewModel(c: AppContainer) : BaseVM(c) {
    val state = MutableStateFlow<Load<AppSettings>>(Load.Loading)
    val saving = MutableStateFlow(false)
    val errors = MutableStateFlow<Map<String, String>>(emptyMap())
    init { load() }

    fun load() {
        viewModelScope.launch {
            state.value = Load.Loading
            state.value = when (val r = lib.settings()) {
                is ApiResult.Success -> Load.Ready(r.data)
                is ApiResult.Error -> Load.Error(r.message)
            }
        }
    }

    fun save(rate: String, days: String, max: String, block: String) {
        val bad = buildMap {
            if (rate.toDoubleOrNull()?.let { it >= 0 } != true) put("daily_fine_rate", str(R.string.err_amount))
            if ((days.toIntOrNull() ?: 0) < 1) put("loan_days", str(R.string.err_copies))
            if ((max.toIntOrNull() ?: 0) < 1) put("max_books_per_member", str(R.string.err_copies))
            if (block.toDoubleOrNull()?.let { it >= 0 } != true) put("fine_block_limit", str(R.string.err_amount))
        }
        errors.value = bad
        if (bad.isNotEmpty()) return
        viewModelScope.launch {
            saving.value = true
            when (val r = lib.saveSettings(mapOf("daily_fine_rate" to rate, "loan_days" to days, "max_books_per_member" to max, "fine_block_limit" to block))) {
                is ApiResult.Success -> { ok(str(R.string.saved)); state.value = Load.Ready(r.data) }
                is ApiResult.Error -> { errors.value = r.errors ?: emptyMap(); fail(r.message) }
            }
            saving.value = false
        }
    }
}