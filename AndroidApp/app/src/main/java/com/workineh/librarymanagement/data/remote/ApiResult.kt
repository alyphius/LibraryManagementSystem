package com.workineh.librarymanagement.data.remote

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.workineh.librarymanagement.data.model.ApiResponse
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val message: String) : ApiResult<T>()
    data class Error(
        val message: String,
        val code: Int = 0,
        val errors: Map<String, String>? = null,
        val isNetwork: Boolean = false,
    ) : ApiResult<Nothing>()
}

const val NETWORK_ERROR = "Cannot reach the server. Check your internet connection and make sure XAMPP (Apache and MySQL) is running."

private val gson = Gson()

fun parseError(code: Int, raw: String?): ApiResult.Error {
    val parsed = try { gson.fromJson(raw, ApiResponse::class.java) } catch (e: Exception) { null }
    val msg = parsed?.message?.takeIf { it.isNotBlank() } ?: when (code) {
        401 -> "Your session has expired. Please log in again."
        403 -> "You do not have permission to do that."
        404 -> "The requested item was not found."
        in 500..599 -> "The server had a problem. Please try again later."
        else -> "Unexpected response from the server (HTTP $code)."
    }
    return ApiResult.Error(msg, code, parsed?.errors)
}

/** Runs a Retrofit call and converts every outcome (including network failure) into an [ApiResult]. Never throws. */
suspend fun <T> safeApi(call: suspend () -> Response<ApiResponse<T>>): ApiResult<T> =
    try {
        val r = call()
        if (r.isSuccessful) {
            val body = r.body()
            if (body != null && body.success) {
                @Suppress("UNCHECKED_CAST")
                ApiResult.Success(body.data as T, body.message ?: "")
            } else ApiResult.Error(body?.message ?: "Unexpected response from the server", r.code(), body?.errors)
        } else parseError(r.code(), r.errorBody()?.string())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ApiResult.Error(NETWORK_ERROR, 0, null, true)
    } catch (e: JsonParseException) {
        ApiResult.Error("The server returned an unexpected response. Check that the API is installed correctly.", 0)
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Something went wrong. Please try again.", 0)
    }
