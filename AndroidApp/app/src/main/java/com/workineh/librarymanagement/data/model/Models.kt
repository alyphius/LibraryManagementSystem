package com.workineh.librarymanagement.data.model

import com.google.gson.annotations.SerializedName

// Every field has a default so Gson can always build the object (Kotlin then generates a no-arg constructor).

data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null,
    val errors: Map<String, String>? = null,
)

data class PageData<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
)

data class UserProfile(
    val id: Int = 0,
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val phone: String? = null,
    @SerializedName("profile_photo") val profilePhoto: String? = null,
    val status: String = "active",
    val role: String = "member",
    @SerializedName("member_id") val memberId: Int? = null,
    @SerializedName("member_code") val memberCode: String? = null,
    @SerializedName("department_id") val departmentId: Int? = null,
    val department: String? = null,
    val address: String? = null,
)

data class AuthData(
    val token: String = "",
    @SerializedName("expires_at") val expiresAt: String = "",
    val user: UserProfile = UserProfile(),
)

data class ResetData(@SerializedName("dev_reset_code") val devResetCode: String? = null)

data class Category(
    val id: Int = 0, val name: String = "", val description: String? = null,
    @SerializedName("book_count") val bookCount: Int = 0,
)

data class Author(
    val id: Int = 0, val name: String = "", val bio: String? = null,
    @SerializedName("book_count") val bookCount: Int = 0,
)

data class Publisher(
    val id: Int = 0, val name: String = "", val address: String? = null, val phone: String? = null, val email: String? = null,
    @SerializedName("book_count") val bookCount: Int = 0,
)

data class Department(val id: Int = 0, val name: String = "")

data class Book(
    val id: Int = 0,
    val title: String = "",
    val isbn: String = "",
    @SerializedName("publisher_id") val publisherId: Int? = null,
    @SerializedName("publisher_name") val publisherName: String? = null,
    @SerializedName("category_id") val categoryId: Int? = null,
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("publication_year") val publicationYear: Int? = null,
    val edition: String? = null,
    val description: String? = null,
    @SerializedName("total_copies") val totalCopies: Int = 0,
    @SerializedName("available_copies") val availableCopies: Int = 0,
    @SerializedName("borrowed_copies") val borrowedCopies: Int = 0,
    @SerializedName("cover_image") val coverImage: String? = null,
    @SerializedName("file_name") val fileName: String? = null,
    @SerializedName("file_type") val fileType: String? = null,
    @SerializedName("has_file") val hasFile: Boolean = false,
    val authors: String = "",
    @SerializedName("author_ids") val authorIds: List<Int> = emptyList(),
)

data class Member(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int? = null,
    @SerializedName("member_code") val memberCode: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("department_id") val departmentId: Int? = null,
    val department: String? = null,
    val email: String = "",
    val phone: String? = null,
    val address: String? = null,
    val status: String = "active",
    @SerializedName("registered_at") val registeredAt: String = "",
    @SerializedName("active_borrowings") val activeBorrowings: Int = 0,
    @SerializedName("outstanding_fines") val outstandingFines: Double = 0.0,
)

data class Borrowing(
    val id: Int = 0,
    @SerializedName("book_id") val bookId: Int = 0,
    @SerializedName("book_title") val bookTitle: String = "",
    val isbn: String = "",
    @SerializedName("member_id") val memberId: Int = 0,
    @SerializedName("member_name") val memberName: String = "",
    @SerializedName("member_code") val memberCode: String = "",
    @SerializedName("issue_date") val issueDate: String = "",
    @SerializedName("due_date") val dueDate: String = "",
    @SerializedName("return_date") val returnDate: String? = null,
    val status: String = "issued",
    @SerializedName("display_status") val displayStatus: String = "issued",
    @SerializedName("overdue_days") val overdueDays: Int = 0,
    @SerializedName("issued_by_name") val issuedByName: String? = null,
    @SerializedName("returned_by_name") val returnedByName: String? = null,
    @SerializedName("fine_amount") val fineAmount: Double = 0.0,
    @SerializedName("fine_paid") val finePaid: Double = 0.0,
    @SerializedName("fine_status") val fineStatus: String = "none",
)

data class Fine(
    val id: Int = 0,
    @SerializedName("borrowing_id") val borrowingId: Int = 0,
    @SerializedName("member_id") val memberId: Int = 0,
    @SerializedName("member_name") val memberName: String = "",
    @SerializedName("member_code") val memberCode: String = "",
    @SerializedName("book_title") val bookTitle: String = "",
    @SerializedName("due_date") val dueDate: String = "",
    @SerializedName("return_date") val returnDate: String? = null,
    @SerializedName("overdue_days") val overdueDays: Int = 0,
    @SerializedName("daily_rate") val dailyRate: Double = 0.0,
    val amount: Double = 0.0,
    @SerializedName("paid_amount") val paidAmount: Double = 0.0,
    val balance: Double = 0.0,
    val status: String = "unpaid",
    @SerializedName("paid_at") val paidAt: String? = null,
)

data class FinePage(
    val items: List<Fine> = emptyList(),
    val page: Int = 1,
    @SerializedName("total_pages") val totalPages: Int = 1,
    val total: Int = 0,
    val outstanding: Double = 0.0,
    val collected: Double = 0.0,
)

data class ReturnResult(val borrowing: Borrowing? = null, val fine: Fine? = null)

data class PopularBook(
    val id: Int = 0, val title: String = "",
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("borrow_count") val borrowCount: Int = 0,
)

data class Dashboard(
    val role: String = "member",
    @SerializedName("total_titles") val totalTitles: Int = 0,
    @SerializedName("total_copies") val totalCopies: Int = 0,
    @SerializedName("available_copies") val availableCopies: Int = 0,
    @SerializedName("borrowed_copies") val borrowedCopies: Int = 0,
    @SerializedName("overdue_books") val overdueBooks: Int = 0,
    @SerializedName("total_members") val totalMembers: Int = 0,
    @SerializedName("outstanding_fines") val outstandingFines: Double = 0.0,
    @SerializedName("collected_fines") val collectedFines: Double = 0.0,
    @SerializedName("recent_borrowings") val recentBorrowings: List<Borrowing> = emptyList(),
    @SerializedName("overdue_list") val overdueList: List<Borrowing> = emptyList(),
    @SerializedName("popular_books") val popularBooks: List<PopularBook> = emptyList(),
)

data class ChartPoint(val label: String = "", val value: Double = 0.0)

data class ReportSummary(
    @SerializedName("total_titles") val totalTitles: Int = 0,
    @SerializedName("total_copies") val totalCopies: Int = 0,
    @SerializedName("available_copies") val availableCopies: Int = 0,
    @SerializedName("borrowed_copies") val borrowedCopies: Int = 0,
    @SerializedName("overdue_books") val overdueBooks: Int = 0,
    @SerializedName("registered_members") val registeredMembers: Int = 0,
    @SerializedName("borrowing_activities") val borrowingActivities: Int = 0,
    @SerializedName("returned_books") val returnedBooks: Int = 0,
    @SerializedName("unpaid_fines") val unpaidFines: Double = 0.0,
    @SerializedName("collected_fines") val collectedFines: Double = 0.0,
    @SerializedName("borrowings_by_category") val byCategory: List<ChartPoint> = emptyList(),
    @SerializedName("borrowings_by_day") val byDay: List<ChartPoint> = emptyList(),
)

data class AppSettings(
    @SerializedName("daily_fine_rate") val dailyFineRate: String = "2.00",
    @SerializedName("loan_days") val loanDays: String = "14",
    @SerializedName("max_books_per_member") val maxBooksPerMember: String = "3",
    @SerializedName("fine_block_limit") val fineBlockLimit: String = "50.00",
)

data class PaymentInit(
    @SerializedName("tx_ref") val txRef: String = "",
    @SerializedName("checkout_url") val checkoutUrl: String = "",
    val mode: String = "",
    val amount: Double = 0.0,
)

data class PaymentStatus(val status: String = "pending", val fine: Fine? = null)

data class SessionData(
    val token: String,
    val role: String,
    val name: String,
    val email: String,
    val userId: Int,
    val memberId: Int,
    val profilePhoto: String? = null
)