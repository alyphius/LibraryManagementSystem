package com.workineh.librarymanagement

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workineh.librarymanagement.navigation.AppRoot
import com.workineh.librarymanagement.ui.theme.LibraryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LibraryApp).container
        setContent {
            val theme by container.session.themeMode.collectAsStateWithLifecycle("system")
            LibraryTheme(theme) { AppRoot(container) }
        }
    }
}
