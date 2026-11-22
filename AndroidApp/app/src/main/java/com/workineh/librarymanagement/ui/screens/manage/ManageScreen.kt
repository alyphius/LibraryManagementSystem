
package com.workineh.librarymanagement.ui.screens.manage

import androidx.compose.ui.draw.blur
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.navigation.Routes
import com.workineh.librarymanagement.ui.components.*

private data class Tile(
    val label: Int,
    val icon: ImageVector,
    val brush: Brush,
    val route: String
)

private val PurpleGradient = Brush.linearGradient(
    listOf(Color(0xFFB56BFF), Color(0xFF7138DD))
)

private val BlueGradient = Brush.linearGradient(
    listOf(Color(0xFF39C6FF), Color(0xFF2464E8))
)

private val PinkGradient = Brush.linearGradient(
    listOf(Color(0xFFFF78B7), Color(0xFFD52F9C))
)

private val GreenGradient = Brush.linearGradient(
    listOf(Color(0xFF48E5B0), Color(0xFF079B75))
)

private val OrangeGradient = Brush.linearGradient(
    listOf(Color(0xFFFFC46B), Color(0xFFEF7435))
)

private val RedGradient = Brush.linearGradient(
    listOf(Color(0xFFFF7777), Color(0xFFD92F65))
)

@Composable
fun ManageScreen(
    isAdmin: Boolean,
    onNavigate: (String) -> Unit
) {
    val host = remember { SnackbarHostState() }

    val catalog = listOf(
        Tile(R.string.title_categories, Icons.Filled.Category, PurpleGradient, Routes.CATEGORIES),
        Tile(R.string.title_authors, Icons.Filled.AutoStories, BlueGradient, Routes.AUTHORS),
        Tile(R.string.title_publishers, Icons.Filled.Business, OrangeGradient, Routes.PUBLISHERS),
        Tile(R.string.nav_books, Icons.Filled.MenuBook, GreenGradient, Routes.BOOKS)
    )

    val circulation = listOf(
        Tile(R.string.title_members, Icons.Filled.Groups, PinkGradient, Routes.MEMBERS),
        Tile(R.string.title_borrowings, Icons.Filled.SwapHoriz, PurpleGradient, Routes.BORROWINGS),
        Tile(R.string.title_issue, Icons.Filled.LibraryAdd, GreenGradient, Routes.ISSUE),
        Tile(R.string.title_returns, Icons.Filled.AssignmentReturn, BlueGradient, Routes.RETURNS),
        Tile(R.string.title_fines, Icons.Filled.Paid, RedGradient, Routes.FINES),
        Tile(R.string.title_reports, Icons.Filled.BarChart, OrangeGradient, Routes.REPORTS)
    )

    val admin = listOf(
        Tile(R.string.title_staff, Icons.Filled.AdminPanelSettings, RedGradient, Routes.STAFF),
        Tile(R.string.title_settings, Icons.Filled.Settings, BlueGradient, Routes.SETTINGS)
    )

    ScreenScaffold(
        stringResource(R.string.nav_manage),
        null,
        host
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {

            // BLURRED FULL-PAGE LIBRARY PHOTO
            AsyncImage(
                model = "https://images.unsplash.com/photo-1507842217343-583bb7270b66?w=1600",
                contentDescription = "Blurred library background",
                modifier = Modifier
                    .fillMaxSize()
                    .blur(12.dp),
                contentScale = ContentScale.Crop
            )

            // Dark transparent overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66081225))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 15.dp)
                    .padding(top = 12.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {

                // TOP LIBRARY PHOTO
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1521587760476-6c12a4b040da?w=1200",
                        contentDescription = "Modern library",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x330B1230))
                    )
                }

                Section(R.string.manage_catalog, catalog, onNavigate)

                Section(R.string.manage_circulation, circulation, onNavigate)

                if (isAdmin) {
                    Section(R.string.manage_admin, admin, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: Int,
    tiles: List<Tile>,
    onNavigate: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Text(
            text = stringResource(title),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        tiles.chunked(2).forEach { pair ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                pair.forEach { tile ->

                    // COLORFUL BUTTON - NO WHITE CARD
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(76.dp),
                        onClick = { onNavigate(tile.route) },
                        shape = RoundedCornerShape(15.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp
                    ) {

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tile.brush)
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color.Black.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(7.dp))

                                Text(
                                    text = stringResource(tile.label),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
