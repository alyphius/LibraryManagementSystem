package com.workineh.librarymanagement.ui.screens.categories

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.runtime.Composable
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.viewmodel.EntityKind

@Composable
fun CategoriesScreen(container: AppContainer, onBack: () -> Unit) = SimpleCrudScreen(container, EntityKind.CATEGORY, Icons.Filled.Category, onBack)
