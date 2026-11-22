package com.workineh.librarymanagement.di

import android.content.Context
import androidx.room.Room
import com.workineh.librarymanagement.data.local.AppDatabase
import com.workineh.librarymanagement.data.local.SessionManager
import com.workineh.librarymanagement.data.remote.NetworkModule
import com.workineh.librarymanagement.data.repository.AuthRepository
import com.workineh.librarymanagement.data.repository.BookRepository
import com.workineh.librarymanagement.data.repository.LibraryRepository

/** Manual dependency container (no DI framework needed for this project size). */
class AppContainer(val context: Context) {
    val session = SessionManager(context)
    private val api = NetworkModule.create(session)
    private val db = Room.databaseBuilder(context, AppDatabase::class.java, "library_cache.db").fallbackToDestructiveMigration().build()

    val authRepository = AuthRepository(api, session, db.bookDao())
    val bookRepository = BookRepository(api, db.bookDao())
    val libraryRepository = LibraryRepository(api)
}
