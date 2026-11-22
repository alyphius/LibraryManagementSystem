package com.workineh.librarymanagement.ui.screens.publishers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.runtime.Composable
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.screens.categories.SimpleCrudScreen
import com.workineh.librarymanagement.viewmodel.EntityKind

@Composable
fun PublishersScreen(container: AppContainer, onBack: () -> Unit) = SimpleCrudScreen(container, EntityKind.PUBLISHER, Icons.Filled.Business, onBack)
