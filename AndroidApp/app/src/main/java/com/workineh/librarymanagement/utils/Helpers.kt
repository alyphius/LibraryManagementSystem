package com.workineh.librarymanagement.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Patterns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Validators {
    fun email(v: String) = Patterns.EMAIL_ADDRESS.matcher(v.trim()).matches()
    fun password(v: String) = v.length >= 8 && v.any { it.isLetter() } && v.any { it.isDigit() }
    fun year(v: String): Boolean {
        if (v.isBlank()) return true
        val y = v.toIntOrNull() ?: return false
        return y in 1000..(Calendar.getInstance().get(Calendar.YEAR) + 1)
    }

    fun isbn(raw: String): Boolean {
        val v = raw.replace("-", "").replace(" ", "").uppercase()
        if (Regex("^\\d{13}$").matches(v)) {
            return v.mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum() % 10 == 0
        }
        if (Regex("^\\d{9}[\\dX]$").matches(v)) {
            return v.mapIndexed { i, c -> (if (c == 'X') 10 else c - '0') * (10 - i) }.sum() % 11 == 0
        }
        return false
    }
}

object Dates {
    private fun fmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fun today(): String = fmt().format(Date())
    fun plusDays(days: Int): String = fmt().format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }.time)
    fun fromMillisUtc(ms: Long): String = fmt().apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ms))
    fun toMillisUtc(date: String): Long? = try {
        fmt().apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(date)?.time
    } catch (e: Exception) { null }
    fun hourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}

fun money(currency: String, v: Double): String = "$currency ${String.format(Locale.US, "%.2f", v)}"

/** Copies a picked content:// file into the cache and wraps it as a multipart part named "file". */
fun uriToPart(context: Context, uri: Uri): MultipartBody.Part? {
    return try {
        val name = displayName(context, uri) ?: "upload"
        val dir = File(context.cacheDir, "uploads").apply { mkdirs() }
        val out = File(dir, name)

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return null

        inputStream.use { input ->
            out.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        val mime = context.contentResolver.getType(uri)?.toMediaTypeOrNull()

        MultipartBody.Part.createFormData(
            "file",
            name,
            out.asRequestBody(mime)
        )
    } catch (e: Exception) {
        null
    }
}

fun displayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (i >= 0 && c.moveToFirst()) c.getString(i) else null
    }
