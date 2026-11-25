package com.workineh.librarymanagement.data.repository

import com.workineh.librarymanagement.data.local.BookDao
import com.workineh.librarymanagement.data.local.SessionManager
import com.workineh.librarymanagement.data.local.toBook
import com.workineh.librarymanagement.data.local.toEntity
import com.workineh.librarymanagement.data.model.*
import com.workineh.librarymanagement.data.remote.ApiResult
import com.workineh.librarymanagement.data.remote.ApiService
import com.workineh.librarymanagement.data.remote.NETWORK_ERROR
import com.workineh.librarymanagement.data.remote.parseError
import com.workineh.librarymanagement.data.remote.safeApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import java.io.File
import java.io.IOException

private fun Map<String, Any?>.queryMap(): Map<String, String> =
    entries.filter { it.value != null && it.value.toString().isNotBlank() }.associate { it.key to it.value.toString() }

class AuthRepository(private val api: ApiService, private val session: SessionManager, private val bookDao: BookDao) {
    suspend fun login(email: String, password: String, remember: Boolean): ApiResult<AuthData> {
        val r = safeApi { api.login(mapOf("email" to email.trim(), "password" to password, "remember" to remember)) }
        if (r is ApiResult.Success) session.save(r.data, remember, email.trim())
        return r
    }

    suspend fun register(body: Map<String, Any?>) = safeApi { api.register(body) }

    suspend fun logout() {
        if (session.cachedToken != null) safeApi { api.logout() }   // best effort: invalidates the token on the server
        session.clear()
        bookDao.clear()
    }

    suspend fun forgot(email: String) = safeApi { api.forgotPassword(mapOf("email" to email.trim())) }
    suspend fun reset(email: String, code: String, password: String) =
        safeApi { api.resetPassword(mapOf("email" to email.trim(), "code" to code.trim(), "new_password" to password)) }

    suspend fun me() = safeApi { api.me() }
    suspend fun uploadProfilePhoto(
        file: MultipartBody.Part
    ): ApiResult<UserProfile> {
        return safeApi {
            api.uploadProfilePhoto(file)
        }
    }
    suspend fun updateProfile(body: Map<String, Any?>): ApiResult<UserProfile> {
        val r = safeApi { api.updateProfile(body) }
        if (r is ApiResult.Success) session.updateName(r.data.fullName)
        return r
    }

    suspend fun changePassword(current: String, new: String) =
        safeApi { api.changePassword(mapOf("current_password" to current, "new_password" to new)) }
}

data class BookPage(val items: List<Book>, val page: Int, val totalPages: Int, val fromCache: Boolean = false)

class BookRepository(private val api: ApiService, private val dao: BookDao) {
    /** Server-side search/filter/pagination; falls back to the Room cache when the network is unreachable. */
    suspend fun list(search: String, categoryId: Int, page: Int, availableOnly: Boolean = false): ApiResult<BookPage> {
        val q = mapOf("search" to search, "category_id" to categoryId.takeIf { it > 0 }, "page" to page, "per_page" to 20, "available" to if (availableOnly) 1 else null)
        return when (val r = safeApi { api.books(q.queryMap()) }) {
            is ApiResult.Success -> {
                dao.upsertAll(r.data.items.map { it.toEntity() })
                ApiResult.Success(BookPage(r.data.items, r.data.page, r.data.totalPages), r.message)
            }
            is ApiResult.Error -> if (r.isNetwork) {
                val cached = dao.search(search.trim(), categoryId).map { it.toBook() }.filter { !availableOnly || it.availableCopies > 0 }
                if (page == 1 && cached.isNotEmpty()) ApiResult.Success(BookPage(cached, 1, 1, fromCache = true), "offline") else r
            } else r
        }
    }

    suspend fun get(id: Int) = safeApi { api.book(id) }

    suspend fun save(id: Int, body: Map<String, Any?>): ApiResult<Book> =
        if (id == 0) safeApi { api.createBook(body) } else safeApi { api.updateBook(id, body) }

    suspend fun delete(id: Int): ApiResult<Any> {
        val r = safeApi { api.deleteBook(id) }
        if (r is ApiResult.Success) dao.delete(id)
        return r
    }

    suspend fun uploadCover(id: Int, part: MultipartBody.Part) = safeApi { api.uploadCover(id, part) }
    suspend fun uploadFile(id: Int, part: MultipartBody.Part) = safeApi { api.uploadBookFile(id, part) }

    /** Streams the book file to the cache folder so another app can open it. */
    suspend fun download(id: Int, fileName: String, cacheDir: File): ApiResult<File> = withContext(Dispatchers.IO) {
        try {
            val r = api.downloadBook(id)
            if (!r.isSuccessful) return@withContext parseError(r.code(), r.errorBody()?.string())
            val body = r.body() ?: return@withContext ApiResult.Error("The server sent an empty file")
            val dir = File(cacheDir, "book_files").apply { mkdirs() }
            val out = File(dir, fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            body.byteStream().use { input -> out.outputStream().use { input.copyTo(it) } }
            ApiResult.Success(out, "ok")
        } catch (e: IOException) {
            ApiResult.Error(NETWORK_ERROR, 0, null, true)
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Download failed")
        }
    }
}

/** Everything that is not authentication or the book catalog. */
class LibraryRepository(private val api: ApiService) {
    suspend fun dashboard() = safeApi { api.dashboard() }

    suspend fun categories(search: String = "") = safeApi { api.categories(mapOf("search" to search).queryMap()) }
    suspend fun authors(search: String = "") = safeApi { api.authors(mapOf("search" to search).queryMap()) }
    suspend fun publishers(search: String = "") = safeApi { api.publishers(mapOf("search" to search).queryMap()) }

    suspend fun saveCategory(id: Int, b: Map<String, Any?>) = if (id == 0) safeApi { api.createCategory(b) } else safeApi { api.updateCategory(id, b) }
    suspend fun saveAuthor(id: Int, b: Map<String, Any?>) = if (id == 0) safeApi { api.createAuthor(b) } else safeApi { api.updateAuthor(id, b) }
    suspend fun savePublisher(id: Int, b: Map<String, Any?>) = if (id == 0) safeApi { api.createPublisher(b) } else safeApi { api.updatePublisher(id, b) }
    suspend fun deleteCategory(id: Int) = safeApi { api.deleteCategory(id) }
    suspend fun deleteAuthor(id: Int) = safeApi { api.deleteAuthor(id) }
    suspend fun deletePublisher(id: Int) = safeApi { api.deletePublisher(id) }

    suspend fun members(search: String, status: String, page: Int) =
        safeApi { api.members(mapOf("search" to search, "status" to status, "page" to page, "per_page" to 20).queryMap()) }
    suspend fun member(id: Int) = safeApi { api.member(id) }
    suspend fun saveMember(id: Int, b: Map<String, Any?>) = if (id == 0) safeApi { api.createMember(b) } else safeApi { api.updateMember(id, b) }
    suspend fun deleteMember(id: Int) = safeApi { api.deleteMember(id) }
    suspend fun departments() = safeApi { api.departments() }

    suspend fun createDepartment(name: String) =
        safeApi {
            api.createDepartment(
                mapOf("name" to name.trim())
            )
        }

    suspend fun borrowings(status: String, search: String, memberId: Int, page: Int) =
        safeApi { api.borrowings(mapOf("status" to status, "search" to search, "member_id" to memberId.takeIf { it > 0 }, "page" to page, "per_page" to 20).queryMap()) }
    suspend fun issue(bookId: Int, memberId: Int, dueDate: String, notes: String) =
        safeApi { api.issueBook(mapOf("book_id" to bookId, "member_id" to memberId, "due_date" to dueDate, "notes" to notes.ifBlank { null })) }
    suspend fun returnBook(borrowingId: Int) = safeApi { api.returnBook(mapOf("borrowing_id" to borrowingId)) }

    suspend fun fines(status: String, search: String, page: Int) =
        safeApi { api.fines(mapOf("status" to status, "search" to search, "page" to page, "per_page" to 20).queryMap()) }
    suspend fun payFine(id: Int, amount: Double, method: String) = safeApi { api.payFine(id, mapOf("amount" to amount, "method" to method)) }

    suspend fun initiatePayment(fineId: Int, amount: Double) = safeApi { api.initiatePayment(mapOf("fine_id" to fineId, "amount" to amount)) }
    suspend fun verifyPayment(ref: String) = safeApi { api.verifyPayment(ref) }

    suspend fun settings() = safeApi { api.settings() }
    suspend fun saveSettings(b: Map<String, Any?>) = safeApi { api.updateSettings(b) }
    suspend fun report(from: String, to: String, categoryId: Int) =
        safeApi { api.report(mapOf("from" to from, "to" to to, "category_id" to categoryId.takeIf { it > 0 }).queryMap()) }

    suspend fun staff() = safeApi { api.staff() }
    suspend fun saveStaff(id: Int, b: Map<String, Any?>) = if (id == 0) safeApi { api.createStaff(b) } else safeApi { api.updateStaff(id, b) }
    suspend fun deleteStaff(id: Int) = safeApi { api.deleteStaff(id) }
}