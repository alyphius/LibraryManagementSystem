
package com.workineh.librarymanagement.ui.screens.books

import android.content.ActivityNotFoundException
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.workineh.librarymanagement.R
import com.workineh.librarymanagement.data.model.Book
import com.workineh.librarymanagement.di.AppContainer
import com.workineh.librarymanagement.ui.components.*
import com.workineh.librarymanagement.ui.theme.*
import com.workineh.librarymanagement.utils.displayName
import com.workineh.librarymanagement.viewmodel.*

private val BooksBackground = Color(0xFF10172D)

@Composable
fun BooksScreen(
    container: AppContainer,
    isStaff: Boolean,
    onBook: (Int) -> Unit,
    onAdd: () -> Unit
) {
    val vm = appVm { BooksViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val cat by vm.categoryId.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()

    val host = remember { SnackbarHostState() }
    SnackbarMessages(vm.msg, host, vm::clearMsg)

    ScreenScaffold(
        stringResource(R.string.nav_books),
        null,
        host,
        floatingActionButton = {
            if (isStaff) Fab(onAdd)
        }
    ) { pad ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1507842217343-583bb7270b66?w=1200",
                contentDescription = "Library background",
                modifier = Modifier
                    .fillMaxSize()
                    .blur(3.dp),
                contentScale = ContentScale.Crop
            )

            Box(
               modifier = Modifier
                   .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                               Color(0x1E735A9F),
                                Color(0xE61F2128),
                               Color(0xED424252)
                           )
                       )
                    )
          )

            PagedColumn(
                ui,
                vm::reload,
                vm::loadMore,
                {
                    EmptyState(
                        Icons.Filled.SearchOff,
                        stringResource(R.string.empty_books_title),
                        stringResource(R.string.empty_books_sub)
                    )
                },
                Modifier.fillMaxSize(),
                header = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 14.dp,
                            bottom = 12.dp
                        )
                    ) {

                        // BOOKS COLLECTION PHOTO BANNER

                        SearchField(
                            query,
                            { vm.query.value = it },
                            stringResource(R.string.search_books_hint)
                        )

                        FilterChips(
                            listOf("0" to stringResource(R.string.all)) +
                                    cats.map { it.id.toString() to it.name },
                            cat.toString(),
                            { vm.categoryId.value = it.toInt() }
                        )

                        if (ui.offline) {
                            Text(
                                stringResource(R.string.offline_catalog),
                                color = Color(0xFFFFD180),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            ) { book ->
                BookRow(
                    book,
                    onClick = { onBook(book.id) }
                )
            }
        }
    }
}

@Composable
fun BookRow(
    b: Book,
    onClick: () -> Unit
) {
    AppCard(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            BookCover(b.coverImage)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    b.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF168A25),
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                if (b.authors.isNotBlank()) {
                    Text(
                        stringResource(R.string.by_author, b.authors),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF13D0E8),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Text(
                    listOfNotNull(b.categoryName, b.publisherName)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF093EE1),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                if (!b.description.isNullOrBlank()) {
                    Text(
                        b.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF53657D),
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(3.dp))

                // BRIGHT GREEN STATUS IN THE RIGHT CORNER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (b.availableCopies > 0)
                            Color(0xFF16C784)
                        else
                            Color(0xFFFF5C70)
                    ) {
                        Text(
                            if (b.availableCopies > 0)
                                stringResource(
                                    R.string.available_n,
                                    b.availableCopies
                                )
                            else
                                stringResource(R.string.unavailable),
                            modifier = Modifier.padding(
                                horizontal = 11.dp,
                                vertical = 5.dp
                            ),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookDetailScreen(
    container: AppContainer,
    id: Int,
    isStaff: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val vm = appVm("book$id") {
        BookDetailViewModel(container, id)
    }

    val state by vm.book.collectAsStateWithLifecycle()
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    val downloading by vm.downloading.collectAsStateWithLifecycle()
    val file by vm.fileToOpen.collectAsStateWithLifecycle()

    var confirm by remember { mutableStateOf(false) }

    val host = remember { SnackbarHostState() }
    val context = LocalContext.current
    val noViewer = stringResource(R.string.no_viewer)

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    LaunchedEffect(deleted) {
        if (deleted) onBack()
    }

    LaunchedEffect(file) {
        file?.let { f ->
            val uri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                f
            )

            val mime = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"

            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, mime)
                        .addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                        )
                )
            } catch (e: ActivityNotFoundException) {
                host.showSnackbar(noViewer)
            }

            vm.fileHandled()
        }
    }

    ScreenScaffold(
        stringResource(R.string.title_book_details),
        onBack,
        host,
        actions = {
            if (isStaff && state is Load.Ready) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        stringResource(R.string.action_edit)
                    )
                }

                IconButton(onClick = { confirm = true }) {
                    Icon(
                        Icons.Filled.Delete,
                        stringResource(R.string.action_delete)
                    )
                }
            }
        }
    ) { pad ->

        Box(
            Modifier
                .fillMaxSize()
                .padding(pad)
        ) {

            // WHITE AND BLUE BACKGROUND
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFB5CEE8),
                                Color(0xFF98C471),
                                Color(0xFF77849A)
                            )
                        )
                    )
            )

            when (val s = state) {
                is Load.Loading -> LoadingBox()

                is Load.Error -> ErrorState(
                    s.message,
                    vm::load
                )

                is Load.Ready -> {
                    val b = s.data

                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        // BOOK COVER AND TITLE CARD
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White,
                            shadowElevation = 5.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Color.White)
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BookCover(
                                    b.coverImage,
                                    size = 110.dp
                                )

                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        b.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFF123B75)
                                    )

                                    if (b.authors.isNotBlank()) {
                                        Text(
                                            stringResource(
                                                R.string.by_author,
                                                b.authors
                                            ),
                                            color = Color(0xFF52739F)
                                        )
                                    }

                                    if (b.availableCopies > 0) {
                                        StatusChip(
                                            stringResource(
                                                R.string.available_n,
                                                b.availableCopies
                                            ),
                                            Emerald
                                        )
                                    } else {
                                        StatusChip(
                                            stringResource(R.string.unavailable),
                                            Coral
                                        )
                                    }
                                }
                            }
                        }

                        // BOOK INFORMATION CARD
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            shadowElevation = 5.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(Color.White)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    "BOOK INFORMATION",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF1769AA)
                                )

                                Spacer(Modifier.height(10.dp))

                                DetailLine(
                                    stringResource(R.string.book_isbn),
                                    b.isbn
                                )

                                DetailLine(
                                    stringResource(R.string.book_category),
                                    b.categoryName.orEmpty()
                                )

                                DetailLine(
                                    stringResource(R.string.book_publisher),
                                    b.publisherName.orEmpty()
                                )

                                DetailLine(
                                    stringResource(R.string.book_year),
                                    b.publicationYear?.toString().orEmpty()
                                )

                                DetailLine(
                                    stringResource(R.string.book_edition),
                                    b.edition.orEmpty()
                                )

                                DetailLine(
                                    stringResource(R.string.book_copies),
                                    stringResource(
                                        R.string.copies_summary,
                                        b.totalCopies,
                                        b.availableCopies,
                                        b.borrowedCopies
                                    )
                                )
                            }
                        }

                        // BOOK DESCRIPTION CARD
                        if (!b.description.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 5.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(Color.White)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.book_description),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFF123B75)
                                    )

                                    Text(
                                        b.description,
                                        color = Color(0xFF52739F)
                                    )
                                }
                            }
                        }

                        // OPEN BOOK FILE
                        if (b.hasFile) {
                            GradientButton(
                                if (downloading) {
                                    stringResource(R.string.downloading)
                                } else {
                                    stringResource(R.string.open_file) +
                                            " (." + b.fileType.orEmpty() + ")"
                                },
                                {
                                    vm.openFile(
                                        b.fileName ?: "book." + b.fileType
                                    )
                                },
                                loading = downloading,
                                icon = Icons.Filled.FileOpen
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirm) {
        ConfirmDialog(
            stringResource(R.string.delete_book_title),
            stringResource(R.string.delete_book_text),
            stringResource(R.string.action_delete),
            {
                confirm = false
                vm.delete()
            },
            {
                confirm = false
            },
            danger = true
        )
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String
) {
    if (value.isBlank()) return

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            color = Color(0xFF52739F)
        )

        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFF123B75)
        )
    }
}

@Composable
fun BookFormScreen(
    container: AppContainer,
    id: Int,
    onBack: () -> Unit
) {
    val vm = appVm("bookform$id") {
        BookFormViewModel(container, id)
    }

    val ui by vm.ui.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val context = LocalContext.current

    SnackbarMessages(vm.msg, host, vm::clearMsg)

    LaunchedEffect(ui.saved) {
        if (ui.saved) onBack()
    }

    ScreenScaffold(
        stringResource(
            if (id == 0) R.string.title_add_book
            else R.string.title_edit_book
        ),
        onBack,
        host
    ) { pad ->

        Box(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFE5E7EF),
                            Color(0xFFF9F9FA)
                        )
                    )
                )
        ) {
            when {
                ui.loading -> LoadingBox()

                ui.loadError != null -> ErrorState(
                    ui.loadError!!,
                    vm::load
                )

                else -> {
                    val b = ui.book

                    var title by rememberSaveable {
                        mutableStateOf(b?.title.orEmpty())
                    }
                    var isbn by rememberSaveable {
                        mutableStateOf(b?.isbn.orEmpty())
                    }
                    var year by rememberSaveable {
                        mutableStateOf(
                            b?.publicationYear?.toString().orEmpty()
                        )
                    }
                    var edition by rememberSaveable {
                        mutableStateOf(b?.edition.orEmpty())
                    }
                    var desc by rememberSaveable {
                        mutableStateOf(b?.description.orEmpty())
                    }
                    var copies by rememberSaveable {
                        mutableStateOf(
                            b?.totalCopies?.toString() ?: "1"
                        )
                    }
                    var catId by rememberSaveable {
                        mutableIntStateOf(b?.categoryId ?: 0)
                    }
                    var pubId by rememberSaveable {
                        mutableIntStateOf(b?.publisherId ?: 0)
                    }
                    var newPublisherName by rememberSaveable {
                        mutableStateOf("")
                    }

                    var newAuthorName by rememberSaveable {
                        mutableStateOf("")
                    }

                    var addOtherAuthor by rememberSaveable {
                        mutableStateOf(false)
                    }
                    var authorIds by remember {
                        mutableStateOf(
                            b?.authorIds?.toSet() ?: emptySet()
                        )
                    }
                    var coverUri by remember {
                        mutableStateOf<android.net.Uri?>(null)
                    }
                    var fileUri by remember {
                        mutableStateOf<android.net.Uri?>(null)
                    }
                    var pickAuthors by remember {
                        mutableStateOf(false)
                    }

                    val coverPicker =
                        rememberLauncherForActivityResult(
                            ActivityResultContracts.GetContent()
                        ) {
                            coverUri = it ?: coverUri
                        }

                    val filePicker =
                        rememberLauncherForActivityResult(
                            ActivityResultContracts.GetContent()
                        ) {
                            fileUri = it ?: fileUri
                        }

                    FormColumn(Modifier.padding(pad)) {
                        AppTextField(
                            title,
                            { title = it },
                            stringResource(R.string.book_title),
                            icon = Icons.Filled.Title,
                            error = ui.errors["title"]
                        )

                        AppTextField(
                            isbn,
                            { isbn = it },
                            stringResource(R.string.book_isbn),
                            icon = Icons.Filled.QrCode,
                            error = ui.errors["isbn"]
                        )

                        DropdownField(
                            stringResource(R.string.book_category),
                            ui.categories.map { it.id to it.name },
                            catId,
                            { catId = it },
                            error = ui.errors["category_id"]
                        )

                        DropdownField(
                            stringResource(R.string.book_publisher),
                            ui.publishers.map { it.id to it.name } +
                                    (-1 to "Other"),
                            pubId,
                            { pubId = it },
                            allowNone = true
                        )

                        if (pubId == -1) {
                            AppTextField(
                                newPublisherName,
                                { newPublisherName = it },
                                "Enter new publisher name",
                                icon = Icons.Filled.Business,
                                error = ui.errors["publisher"]
                            )
                        }

                        OutlinedButton(
                            onClick = { pickAuthors = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Person, null)

                            Spacer(Modifier.width(8.dp))

                            Text(
                                ui.authors
                                    .filter { it.id in authorIds }
                                    .joinToString { it.name }
                                    .ifBlank {
                                        stringResource(R.string.pick_authors)
                                    },
                                maxLines = 1
                            )
                        }

                        if (addOtherAuthor) {
                            AppTextField(
                                newAuthorName,
                                { newAuthorName = it },
                                "Enter new author name",
                                icon = Icons.Filled.PersonAdd,
                                error = ui.errors["author"]
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppTextField(
                                year,
                                { year = it },
                                stringResource(R.string.book_year),
                                Modifier.weight(1f),
                                error = ui.errors["publication_year"],
                                keyboardType = KeyboardType.Number
                            )

                            AppTextField(
                                edition,
                                { edition = it },
                                stringResource(R.string.book_edition),
                                Modifier.weight(1f)
                            )
                        }

                        AppTextField(
                            copies,
                            { copies = it },
                            stringResource(R.string.book_copies),
                            error = ui.errors["total_copies"],
                            keyboardType = KeyboardType.Number
                        )

                        AppTextField(
                            desc,
                            { desc = it },
                            stringResource(R.string.book_description),
                            singleLine = false,
                            minLines = 3
                        )

                        OutlinedButton(
                            onClick = { coverPicker.launch("image/*") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Image, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (coverUri != null) {
                                    stringResource(R.string.cover_selected)
                                } else {
                                    stringResource(R.string.pick_cover)
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = { filePicker.launch("*/*") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AttachFile, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                fileUri?.let {
                                    stringResource(
                                        R.string.file_selected,
                                        displayName(context, it).orEmpty()
                                    )
                                } ?: stringResource(R.string.pick_file),
                                maxLines = 2
                            )
                        }

                        GradientButton(
                            stringResource(R.string.action_save),
                            {
                                vm.save(
                                    BookFields(
                                        title = title,
                                        isbn = isbn,
                                        year = year,
                                        edition = edition,
                                        description = desc,
                                        copies = copies,
                                        categoryId = catId,
                                        publisherId = pubId,
                                        authorIds = authorIds,
                                        newAuthorName = newAuthorName,
                                        newPublisherName = newPublisherName,
                                        addOtherAuthor = addOtherAuthor
                                    ),
                                    coverUri,
                                    fileUri
                                )
                            },
                            loading = ui.saving,
                            icon = Icons.Filled.Save
                        )
                    }

                    if (pickAuthors) {
                        AlertDialog(
                            onDismissRequest = {
                                pickAuthors = false
                            },
                            title = {
                                Text(stringResource(R.string.pick_authors))
                            },
                            text = {
                                Column(
                                    Modifier.verticalScroll(rememberScrollState())
                                ) {

                                    // Existing authors
                                    ui.authors.forEach { author ->

                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {

                                            Checkbox(
                                                checked = author.id in authorIds,
                                                onCheckedChange = { checked ->

                                                    authorIds =
                                                        if (checked) {
                                                            authorIds + author.id
                                                        } else {
                                                            authorIds - author.id
                                                        }
                                                }
                                            )

                                            Text(author.name)
                                        }
                                    }

                                    HorizontalDivider()

                                    // Other author option
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {

                                        Checkbox(
                                            checked = addOtherAuthor,
                                            onCheckedChange = {
                                                addOtherAuthor = it
                                            }
                                        )

                                        Text(
                                            "Other - Add a new author",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = { pickAuthors = false }
                                ) {
                                    Text(stringResource(R.string.action_ok))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
