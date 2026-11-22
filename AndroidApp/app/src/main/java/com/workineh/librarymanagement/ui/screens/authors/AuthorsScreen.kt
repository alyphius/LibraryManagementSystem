package com.workineh.librarymanagement.ui.screens.authors

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.screens.categories.SimpleCrudScreen
import com.workineh.librarymanagement.viewmodel.EntityKind

@Composable
fun AuthorsScreen(container: AppContainer, onBack: () -> Unit) = SimpleCrudScreen(container, EntityKind.AUTHOR, Icons.Filled.Edit, onBack)
