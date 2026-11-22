
package com.workineh.librarymanagement.ui.screens.dashboard

import coil.request.CachePolicy
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.workineh.librarymanagement.BuildConfig
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.local.SessionState
import com.workineh.librarymanagement.data.model.Dashboard
import com.workineh.librarymanagement.data.model.SessionData
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.navigation.Routes
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.screens.borrowing.BorrowingRow
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.Dates
import com.workineh.librarymanagement.utils.money
import com.workineh.librarymanagement.viewmodel.DashboardViewModel
import com.workineh.librarymanagement.viewmodel.Load
import com.workineh.librarymanagement.viewmodel.appVm
import kotlinx.coroutines.delay

private data class QuickAction(
    val label: Int,
    val icon: ImageVector,
    val brush: Brush,
    val route: String
)

@Composable
fun DashboardScreen(
    container: AppContainer,
    session: SessionData,
    onNavigate: (String) -> Unit,
    onBook: (Int) -> Unit
) {
    val vm = appVm { DashboardViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()

    // Observe the latest logged-in session.
    // This allows dashboard profile photos to update after a photo change.
    val sessionState by container.session.state.collectAsStateWithLifecycle(
        initialValue = SessionState.Loading
    )

    if (sessionState !is SessionState.LoggedIn) {
        LoadingBox()
        return
    }

    val activeSession =
        (sessionState as SessionState.LoggedIn).data

    val staff = activeSession.role != "member"

    // Automatically update greeting every minute.
    var currentHour by remember {
        mutableIntStateOf(Dates.hourOfDay())
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            currentHour = Dates.hourOfDay()
        }
    }

    val greeting = when (currentHour) {
        in 5..11 -> R.string.greeting_morning
        in 12..17 -> R.string.greeting_afternoon
        else -> R.string.greeting_evening
    }

    val roleLabel = when (activeSession.role) {
        "admin" -> R.string.role_admin
        "librarian" -> R.string.role_librarian
        else -> R.string.role_member
    }

    val photoUrl = dashboardProfilePhotoUrl(activeSession.profilePhoto)
    val context = LocalContext.current

    // User ID + photo path prevent another user's cached photo from appearing.
    val profileImageRequest = remember(
        activeSession.userId,
        photoUrl
    ) {
        photoUrl?.let {
            ImageRequest.Builder(context)
                .data(it)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .diskCachePolicy(CachePolicy.DISABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        // Premium library background.
        AsyncImage(
            model = "https://images.unsplash.com/photo-1507842217343-583bb7270b66?w=1200",
            contentDescription = "Library background",
            modifier = Modifier
                .fillMaxSize()
                .blur(14.dp),
            contentScale = ContentScale.Crop
        )


        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF252A25),
                            0.35f to Color(0xFF282626),
                            0.65f to Color(0xFFDEE8EC),
                            0.82f to Color(0xFFD8DECB),
                            1.0f to Color(0xC4041E1D)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Keep your existing dashboard header and content here.
            }
        }


        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            // COLORFUL DASHBOARD HEADER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            bottomStart = 32.dp,
                            bottomEnd = 32.dp
                        )
                    )
                    .background(BrandGradient)
                    .statusBarsPadding()
                    .padding(20.dp)
            ) {

                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // PROFILE PHOTO AND GREETING
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // Tap photo or initials to open My Profile.
                        if (profileImageRequest != null) {
                            AsyncImage(
                                model = profileImageRequest,
                                contentDescription = "Open My Profile",
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onNavigate(Routes.PROFILE)
                                    },
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.White.copy(alpha = 0.25f)
                                    )
                                    .clickable {
                                        onNavigate(Routes.PROFILE)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    activeSession.name
                                        .trim()
                                        .take(1)
                                        .uppercase(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                stringResource(greeting),
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                activeSession.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                stringResource(roleLabel),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        // Profile shortcut icon.


                    }

                    // LIBRARY PHOTO AND APP TITLE
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {

                        AsyncImage(
                            model = "https://images.unsplash.com/photo-1507842217343-583bb7270b66?w=1000",
                            contentDescription =
                                "Modern library with bookshelves and books",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xE617113D)
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )

                            Spacer(Modifier.width(12.dp))

                            Column {
                                Text(
                                    "LIBRARY MANAGEMENT",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    "SYSTEM",
                                    color = Color(0xFFFFD180),
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge
                                )

                                Text(
                                    "Discover • Read • Learn",
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // SEARCH BOOKS
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onNavigate(Routes.BOOKS)
                            },
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 13.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                stringResource(R.string.search_books_hint),
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            // DASHBOARD CONTENT
            when (val s = state) {
                is Load.Loading -> LoadingBox()

                is Load.Error -> ErrorState(
                    s.message,
                    vm::load
                )

                is Load.Ready -> DashboardContent(
                    s.data,
                    staff,
                    onNavigate,
                    onBook
                )
            }
        }
    }
}

// PROFILE PHOTO URL
private fun dashboardProfilePhotoUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null

    if (
        path.startsWith("http://", ignoreCase = true) ||
        path.startsWith("https://", ignoreCase = true)
    ) {
        return path
    }

    val baseUrl = BuildConfig.BASE_URL
        .trimEnd('/')
        .removeSuffix("/api")
        .trimEnd('/')

    val cleanPath = path.trimStart('/')

    return if (cleanPath.startsWith("uploads/", ignoreCase = true)) {
        "$baseUrl/$cleanPath"
    } else {
        "$baseUrl/uploads/$cleanPath"
    }
}

// DASHBOARD CONTENT
@Composable
private fun DashboardContent(
    d: Dashboard,
    staff: Boolean,
    onNavigate: (String) -> Unit,
    onBook: (Int) -> Unit
) {
    val currency = stringResource(R.string.currency)

    // QUICK ACTIONS
    val actions = if (staff) {
        listOf(
            QuickAction(
                R.string.title_issue,
                Icons.Filled.LibraryAdd,
                PurpleBlueGradient,
                Routes.ISSUE
            ),
            QuickAction(
                R.string.title_returns,
                Icons.Filled.AssignmentReturn,
                GreenGradient,
                Routes.RETURNS
            ),
            QuickAction(
                R.string.title_add_book,
                Icons.Filled.AddBox,
                BluePinkGradient,
                Routes.bookForm(0)
            ),
            QuickAction(
                R.string.title_members,
                Icons.Filled.Groups,
                AmberGradient,
                Routes.MEMBERS
            ),
            QuickAction(
                R.string.title_fines,
                Icons.Filled.Paid,
                CoralGradient,
                Routes.FINES
            ),
            QuickAction(
                R.string.title_reports,
                Icons.Filled.BarChart,
                PurpleBlueGradient,
                Routes.REPORTS
            )
        )
    } else {
        listOf(
            QuickAction(
                R.string.nav_books,
                Icons.Filled.MenuBook,
                PurpleBlueGradient,
                Routes.BOOKS
            ),
            QuickAction(
                R.string.nav_my_books,
                Icons.Filled.History,
                GreenGradient,
                Routes.MY_BOOKS
            ),
            QuickAction(
                R.string.title_fines,
                Icons.Filled.Paid,
                CoralGradient,
                Routes.FINES
            ),
            QuickAction(
                R.string.nav_profile,
                Icons.Filled.Person,
                BluePinkGradient,
                Routes.PROFILE
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // STATISTICS
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                if (staff) {

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            stringResource(R.string.stat_total_books),
                            d.totalCopies.toString(),
                            Icons.Filled.LibraryBooks,
                            PurpleBlueGradient,
                            Modifier.weight(1f)
                        )

                        StatCard(
                            stringResource(R.string.stat_available),
                            d.availableCopies.toString(),
                            Icons.Filled.CheckCircle,
                            GreenGradient,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            stringResource(R.string.stat_borrowed),
                            d.borrowedCopies.toString(),
                            Icons.Filled.SwapHoriz,
                            BluePinkGradient,
                            Modifier.weight(1f)
                        )

                        StatCard(
                            stringResource(R.string.stat_overdue),
                            d.overdueBooks.toString(),
                            Icons.Filled.Warning,
                            CoralGradient,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            stringResource(R.string.stat_members),
                            d.totalMembers.toString(),
                            Icons.Filled.Groups,
                            AmberGradient,
                            Modifier.weight(1f)
                        )

                        StatCard(
                            stringResource(R.string.stat_outstanding),
                            money(currency, d.outstandingFines),
                            Icons.Filled.AccountBalanceWallet,
                            CoralGradient,
                            Modifier.weight(1f)
                        )
                    }

                    StatCard(
                        stringResource(R.string.stat_collected),
                        money(currency, d.collectedFines),
                        Icons.Filled.Paid,
                        GreenGradient,
                        Modifier.fillMaxWidth()
                    )

                } else {

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            stringResource(R.string.stat_my_borrowed),
                            d.borrowedCopies.toString(),
                            Icons.Filled.MenuBook,
                            PurpleBlueGradient,
                            Modifier.weight(1f)
                        )

                        StatCard(
                            stringResource(R.string.stat_overdue),
                            d.overdueBooks.toString(),
                            Icons.Filled.Warning,
                            CoralGradient,
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            stringResource(R.string.stat_available),
                            d.availableCopies.toString(),
                            Icons.Filled.CheckCircle,
                            GreenGradient,
                            Modifier.weight(1f)
                        )

                        StatCard(
                            stringResource(R.string.stat_my_fines),
                            money(currency, d.outstandingFines),
                            Icons.Filled.AccountBalanceWallet,
                            AmberGradient,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // QUICK ACTIONS
        item {
            SectionTitle(
                stringResource(R.string.section_quick_actions)
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(
                    horizontal = 2.dp,
                    vertical = 5.dp
                )
            ) {
                items(actions) { action ->

                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .clickable {
                                onNavigate(action.route)
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        // Colorful icon background
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(action.brush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(27.dp)
                            )
                        }

                        // Action label
                        Text(
                            text = stringResource(action.label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }


        // OVERDUE BOOKS
        if (d.overdueList.isNotEmpty()) {
            item {
                SectionTitle(
                    stringResource(R.string.section_overdue)
                )
            }

            items(d.overdueList) {
                BorrowingRow(
                    it,
                    showMember = staff
                )
            }
        } else {
            item {
                Text(
                    stringResource(R.string.empty_overdue),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // RECENT BORROWINGS
        item {
            SectionTitle(
                stringResource(R.string.section_recent)
            )
        }

        if (d.recentBorrowings.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.empty_recent),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(d.recentBorrowings) {
                BorrowingRow(
                    it,
                    showMember = staff
                )
            }
        }

        // POPULAR BOOKS
        item {
            SectionTitle(
                stringResource(R.string.section_popular)
            )
        }

        if (d.popularBooks.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.empty_popular),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(d.popularBooks) { book ->

                AppCard(
                    Modifier.fillMaxWidth(),
                    onClick = {
                        onBook(book.id)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                book.title,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                book.categoryName.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        StatusChip(
                            "${book.borrowCount}×",
                            VibrantBlue
                        )
                    }
                }
            }
        }
    }
}
