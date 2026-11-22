package com.workineh.librarymanagement.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.local.SessionState
import com.workineh.librarymanagement.data.model.SessionData
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.LoadingBox
import com.workineh.librarymanagement.ui.screens.auth.ForgotPasswordScreen
import com.workineh.librarymanagement.ui.screens.auth.LoginScreen
import com.workineh.librarymanagement.ui.screens.auth.RegisterScreen
import com.workineh.librarymanagement.ui.screens.authors.AuthorsScreen
import com.workineh.librarymanagement.ui.screens.books.BookDetailScreen
import com.workineh.librarymanagement.ui.screens.books.BookFormScreen
import com.workineh.librarymanagement.ui.screens.books.BooksScreen
import com.workineh.librarymanagement.ui.screens.borrowing.BorrowingsScreen
import com.workineh.librarymanagement.ui.screens.borrowing.IssueScreen
import com.workineh.librarymanagement.ui.screens.categories.CategoriesScreen
import com.workineh.librarymanagement.ui.screens.dashboard.DashboardScreen
import com.workineh.librarymanagement.ui.screens.fines.FinesScreen
import com.workineh.librarymanagement.ui.screens.history.HistoryScreen
import com.workineh.librarymanagement.ui.screens.manage.ManageScreen
import com.workineh.librarymanagement.ui.screens.members.MemberFormScreen
import com.workineh.librarymanagement.ui.screens.members.MembersScreen
import com.workineh.librarymanagement.ui.screens.profile.ProfileScreen
import com.workineh.librarymanagement.ui.screens.profile.SettingsScreen
import com.workineh.librarymanagement.ui.screens.profile.StaffScreen
import com.workineh.librarymanagement.ui.screens.publishers.PublishersScreen
import com.workineh.librarymanagement.ui.screens.reports.ReportsScreen
import com.workineh.librarymanagement.ui.screens.returns.ReturnsScreen

@Composable
fun AppRoot(container: AppContainer) {
    val state by container.session.state.collectAsStateWithLifecycle(SessionState.Loading)
    var notice by remember { mutableStateOf<String?>(null) }
    val expired = stringResource(R.string.session_expired)
    LaunchedEffect(Unit) {
        container.session.unauthorizedEvents.collect {
            notice = expired
            container.authRepository.logout()
        }
    }
    when (val s = state) {
        SessionState.Loading -> LoadingBox()
        SessionState.LoggedOut -> AuthNav(container, notice)
        is SessionState.LoggedIn -> MainNav(container, s.data)
    }
}

@Composable
private fun AuthNav(container: AppContainer, notice: String?) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) { LoginScreen(container, { nav.navigate(Routes.REGISTER) }, { nav.navigate(Routes.FORGOT) }, notice) }
        composable(Routes.REGISTER) { RegisterScreen(container) { nav.popBackStack() } }
        composable(Routes.FORGOT) { ForgotPasswordScreen(container) { nav.popBackStack() } }
    }
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

@Composable
private fun MainNav(container: AppContainer, session: SessionData) {
    val nav = rememberNavController()
    val staff = session.role != "member"
    val tabs = if (staff) listOf(
        Tab(Routes.HOME, R.string.nav_home, Icons.Filled.Home), Tab(Routes.BOOKS, R.string.nav_books, Icons.Filled.MenuBook),
        Tab(Routes.MANAGE, R.string.nav_manage, Icons.Filled.Dashboard), Tab(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person),
    ) else listOf(
        Tab(Routes.HOME, R.string.nav_home, Icons.Filled.Home), Tab(Routes.BOOKS, R.string.nav_books, Icons.Filled.MenuBook),
        Tab(Routes.MY_BOOKS, R.string.nav_my_books, Icons.Filled.History), Tab(Routes.PROFILE, R.string.nav_profile, Icons.Filled.Person),
    )
    val tabRoutes = tabs.map { it.route }
    val current = nav.currentBackStackEntryAsState().value?.destination?.route

    fun go(route: String) {
        if (route in tabRoutes) nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        } else nav.navigate(route)
    }
    val back: () -> Unit = { nav.popBackStack() }
    val idArg = listOf(navArgument("id") { type = NavType.IntType })

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (current in tabRoutes) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(selected = current == t.route, onClick = { go(t.route) }, icon = { Icon(t.icon, null) }, label = { Text(stringResource(t.label)) })
                }
            }
        },
    ) { pad: PaddingValues ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(pad)) {
            composable(Routes.HOME) { DashboardScreen(container, session, ::go) { nav.navigate(Routes.book(it)) } }
            composable(Routes.BOOKS) { BooksScreen(container, staff, { nav.navigate(Routes.book(it)) }, { nav.navigate(Routes.bookForm(0)) }) }
            composable(Routes.BOOK, idArg) { e -> val id = e.arguments?.getInt("id") ?: 0
                BookDetailScreen(container, id, staff, back) { nav.navigate(Routes.bookForm(id)) } }
            composable(Routes.BOOK_FORM, idArg) { e -> BookFormScreen(container, e.arguments?.getInt("id") ?: 0, back) }
            composable(Routes.MANAGE) { ManageScreen(session.role == "admin", ::go) }
            composable(Routes.MY_BOOKS) { HistoryScreen(container, 0, stringResource(R.string.title_history), null) { nav.navigate(Routes.FINES) } }
            composable(Routes.PROFILE) { ProfileScreen(container) }
            composable(Routes.CATEGORIES) { CategoriesScreen(container, back) }
            composable(Routes.AUTHORS) { AuthorsScreen(container, back) }
            composable(Routes.PUBLISHERS) { PublishersScreen(container, back) }
            composable(Routes.MEMBERS) {
                MembersScreen(container, back, { nav.navigate(Routes.memberForm(0)) }, { nav.navigate(Routes.memberForm(it)) }, { id, name -> nav.navigate(Routes.memberHistory(id, name)) })
            }
            composable(Routes.MEMBER_FORM, idArg) { e -> MemberFormScreen(container, e.arguments?.getInt("id") ?: 0, back) }
            composable(Routes.MEMBER_HISTORY, listOf(navArgument("id") { type = NavType.IntType }, navArgument("name") { type = NavType.StringType })) { e ->
                HistoryScreen(container, e.arguments?.getInt("id") ?: 0, e.arguments?.getString("name").orEmpty(), back, null)
            }
            composable(Routes.BORROWINGS) { BorrowingsScreen(container, back) { nav.navigate(Routes.ISSUE) } }
            composable(Routes.ISSUE) { IssueScreen(container, back) }
            composable(Routes.RETURNS) { ReturnsScreen(container, back) }
            composable(Routes.FINES) { FinesScreen(container, staff, back) }
            composable(Routes.REPORTS) { ReportsScreen(container, back) }
            composable(Routes.STAFF) { StaffScreen(container, back) }
            composable(Routes.SETTINGS) { SettingsScreen(container, back) }
        }
    }
}
