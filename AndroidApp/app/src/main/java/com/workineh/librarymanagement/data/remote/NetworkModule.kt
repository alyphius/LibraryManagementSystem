package com.workineh.librarymanagement.data.remote

import com.workineh.librarymanagement.BuildConfig
import com.workineh.librarymanagement.data.local.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Adds the bearer token to every request and reports an expired session (HTTP 401). */
class AuthInterceptor(private val session: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = session.cachedToken
        val req = chain.request().newBuilder().apply {
            header("Accept", "application/json")
            if (token != null) header("Authorization", "Bearer $token")
        }.build()
        val resp = chain.proceed(req)
        val path = req.url.encodedPath
        if (resp.code == 401 && token != null && !path.endsWith("auth/login")) session.onUnauthorized()
        return resp
    }
}

object NetworkModule {
    val baseUrl: String = BuildConfig.BASE_URL.let { if (it.endsWith("/")) it else "$it/" }

    fun uploadsUrl(relative: String?): String? = relative?.takeIf { it.isNotBlank() }?.let { baseUrl + "uploads/" + it }

    fun create(session: SessionManager): ApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(session))
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
