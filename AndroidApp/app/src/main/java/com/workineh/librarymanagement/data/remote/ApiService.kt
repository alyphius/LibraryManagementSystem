package com.workineh.librarymanagement.data.remote

import com.workineh.librarymanagement.data.model.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*
import retrofit2.http.Multipart
import retrofit2.http.Part

@JvmSuppressWildcards
interface ApiService {
    @GET("health") suspend fun health(): Response<ApiResponse<Any>>

    // ---- auth
    @POST("auth/register") suspend fun register(@Body body: Map<String, Any?>): Response<ApiResponse<UserProfile>>
    @POST("auth/login") suspend fun login(@Body body: Map<String, Any?>): Response<ApiResponse<AuthData>>
    @POST("auth/logout") suspend fun logout(): Response<ApiResponse<Any>>
    @GET("auth/me") suspend fun me(): Response<ApiResponse<UserProfile>>
    @Multipart
    @POST("auth/profile/photo")
    suspend fun uploadProfilePhoto(
        @Part file: MultipartBody.Part
    ): Response<ApiResponse<UserProfile>>
    @PUT("auth/profile") suspend fun updateProfile(@Body body: Map<String, Any?>): Response<ApiResponse<UserProfile>>
    @POST("auth/change-password") suspend fun changePassword(@Body body: Map<String, Any?>): Response<ApiResponse<Any>>
    @POST("auth/forgot-password") suspend fun forgotPassword(@Body body: Map<String, Any?>): Response<ApiResponse<ResetData?>>
    @POST("auth/reset-password") suspend fun resetPassword(@Body body: Map<String, Any?>): Response<ApiResponse<Any>>

    @GET("dashboard") suspend fun dashboard(): Response<ApiResponse<Dashboard>>

    // ---- books
    @GET("books") suspend fun books(@QueryMap q: Map<String, String>): Response<ApiResponse<PageData<Book>>>
    @GET("books/{id}") suspend fun book(@Path("id") id: Int): Response<ApiResponse<Book>>
    @POST("books") suspend fun createBook(@Body body: Map<String, Any?>): Response<ApiResponse<Book>>
    @PUT("books/{id}") suspend fun updateBook(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Book>>
    @DELETE("books/{id}") suspend fun deleteBook(@Path("id") id: Int): Response<ApiResponse<Any>>
    @Multipart @POST("books/{id}/cover") suspend fun uploadCover(@Path("id") id: Int, @Part file: MultipartBody.Part): Response<ApiResponse<Book>>
    @Multipart @POST("books/{id}/file") suspend fun uploadBookFile(@Path("id") id: Int, @Part file: MultipartBody.Part): Response<ApiResponse<Book>>
    @Streaming @GET("books/{id}/download") suspend fun downloadBook(@Path("id") id: Int): Response<ResponseBody>

    // ---- categories / authors / publishers
    @GET("categories") suspend fun categories(@QueryMap q: Map<String, String>): Response<ApiResponse<List<Category>>>
    @POST("categories") suspend fun createCategory(@Body body: Map<String, Any?>): Response<ApiResponse<Category>>
    @PUT("categories/{id}") suspend fun updateCategory(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Category>>
    @DELETE("categories/{id}") suspend fun deleteCategory(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("authors") suspend fun authors(@QueryMap q: Map<String, String>): Response<ApiResponse<List<Author>>>
    @POST("authors") suspend fun createAuthor(@Body body: Map<String, Any?>): Response<ApiResponse<Author>>
    @PUT("authors/{id}") suspend fun updateAuthor(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Author>>
    @DELETE("authors/{id}") suspend fun deleteAuthor(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("publishers") suspend fun publishers(@QueryMap q: Map<String, String>): Response<ApiResponse<List<Publisher>>>
    @POST("publishers") suspend fun createPublisher(@Body body: Map<String, Any?>): Response<ApiResponse<Publisher>>
    @PUT("publishers/{id}") suspend fun updatePublisher(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Publisher>>
    @DELETE("publishers/{id}") suspend fun deletePublisher(@Path("id") id: Int): Response<ApiResponse<Any>>

    // ---- members
    @GET("members") suspend fun members(@QueryMap q: Map<String, String>): Response<ApiResponse<PageData<Member>>>
    @GET("members/{id}") suspend fun member(@Path("id") id: Int): Response<ApiResponse<Member>>
    @POST("members") suspend fun createMember(@Body body: Map<String, Any?>): Response<ApiResponse<Member>>
    @PUT("members/{id}") suspend fun updateMember(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Member>>
    @DELETE("members/{id}") suspend fun deleteMember(@Path("id") id: Int): Response<ApiResponse<Any>>
    @GET("departments") suspend fun departments(): Response<ApiResponse<List<Department>>>
    @POST("departments")
    suspend fun createDepartment(
        @Body body: Map<String, Any?>
    ): Response<ApiResponse<List<Department>>>
    // ---- circulation
    @GET("borrowings") suspend fun borrowings(@QueryMap q: Map<String, String>): Response<ApiResponse<PageData<Borrowing>>>
    @POST("borrowings") suspend fun issueBook(@Body body: Map<String, Any?>): Response<ApiResponse<Borrowing>>
    @POST("returns") suspend fun returnBook(@Body body: Map<String, Any?>): Response<ApiResponse<ReturnResult>>
    @GET("fines") suspend fun fines(@QueryMap q: Map<String, String>): Response<ApiResponse<FinePage>>
    @POST("fines/{id}/pay") suspend fun payFine(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<Fine>>
    @POST("payments/initiate") suspend fun initiatePayment(@Body body: Map<String, Any?>): Response<ApiResponse<PaymentInit>>
    @GET("payments/{ref}/verify") suspend fun verifyPayment(@Path("ref") ref: String): Response<ApiResponse<PaymentStatus>>
    @GET("settings") suspend fun settings(): Response<ApiResponse<AppSettings>>
    @PUT("settings") suspend fun updateSettings(@Body body: Map<String, Any?>): Response<ApiResponse<AppSettings>>
    @GET("reports/summary") suspend fun report(@QueryMap q: Map<String, String>): Response<ApiResponse<ReportSummary>>

    // ---- staff (administrator)
    @GET("users") suspend fun staff(): Response<ApiResponse<List<UserProfile>>>
    @POST("users") suspend fun createStaff(@Body body: Map<String, Any?>): Response<ApiResponse<UserProfile>>
    @PUT("users/{id}") suspend fun updateStaff(@Path("id") id: Int, @Body body: Map<String, Any?>): Response<ApiResponse<UserProfile>>
    @DELETE("users/{id}") suspend fun deleteStaff(@Path("id") id: Int): Response<ApiResponse<Any>>
}