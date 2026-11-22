
package com.workineh.librarymanagement.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.screens.borrowing.BorrowingRow
import com.workineh.librarymanagement.viewmodel.BorrowingListViewModel
import com.workineh.librarymanagement.viewmodel.appVm
import com.workineh.librarymanagement.ui.components.SnackbarMessages

/**
 * Members see their own history.
 * Staff can pass a member ID.
 */
@Composable
fun HistoryScreen(
    container: AppContainer,
    memberId: Int,
    title: String,
    onBack: (() -> Unit)?,
    onFines: (() -> Unit)?
) {
    val vm = appVm("history$memberId") {
        BorrowingListViewModel(container, memberId, "")
    }

    val ui by vm.ui.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()

    val host = remember { SnackbarHostState() }

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(
        title,
        onBack,
        host,
        actions = {
            if (onFines != null) {
                IconButton(onClick = onFines) {
                    Icon(
                        Icons.Filled.Paid,
                        contentDescription = stringResource(R.string.title_fines)
                    )
                }
            }
        }
    ) { pad ->

        // BOOKSTORE BACKGROUND ONLY
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {

            // Bookshelves and bookstore photograph
            AsyncImage(
                model = "https://images.unsplash.com/photo-1495446815901-a7297e633e8d?w=1200",
                contentDescription = "Bookstore bookshelves background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // 65% white overlay, 35% visible photograph
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.35f))
            )

            // EXISTING HISTORY CONTENT
            PagedColumn(
                ui,
                vm::reload,
                vm::loadMore,
                {
                    EmptyState(
                        Icons.Filled.History,
                        stringResource(R.string.empty_borrowings_title)
                    )
                },
                Modifier
                    .fillMaxSize()
                    .padding(pad),
                header = {
                    FilterChips(
                        listOf(
                            "" to stringResource(R.string.all),
                            "active" to stringResource(R.string.current_books),
                            "returned" to stringResource(R.string.previous_books)
                        ),
                        status,
                        { vm.status.value = it },
                        Modifier.padding(top = 12.dp)
                    )
                }
            ) {
                BorrowingRow(
                    it,
                    showMember = memberId > 0
                )
            }
        }
    }
}
