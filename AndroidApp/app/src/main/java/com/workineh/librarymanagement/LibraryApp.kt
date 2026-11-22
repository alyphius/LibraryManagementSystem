package com.workineh.librarymanagement

import android.app.Application
import com.workineh.librarymanagement.di.AppContainer

class LibraryApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
