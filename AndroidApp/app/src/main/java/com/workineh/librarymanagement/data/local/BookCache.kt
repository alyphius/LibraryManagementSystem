package com.workineh.librarymanagement.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import com.workineh.librarymanagement.data.model.Book

/** Offline copy of the book catalog (Room). */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val isbn: String,
    val authors: String,
    val categoryId: Int,
    val categoryName: String,
    val publisherName: String,
    val publicationYear: Int,
    val edition: String,
    val description: String,
    val totalCopies: Int,
    val availableCopies: Int,
    val borrowedCopies: Int,
    val coverImage: String,
    val fileName: String,
    val fileType: String,
    val hasFile: Boolean,
)

@Dao
interface BookDao {
    @Query(
        "SELECT * FROM books WHERE (:q = '' OR title LIKE '%' || :q || '%' OR isbn LIKE '%' || :q || '%' OR authors LIKE '%' || :q || '%' " +
            "OR categoryName LIKE '%' || :q || '%' OR publisherName LIKE '%' || :q || '%') AND (:cat = 0 OR categoryId = :cat) ORDER BY title"
    )
    suspend fun search(q: String, cat: Int): List<BookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<BookEntity>)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM books")
    suspend fun clear()
}

@Database(entities = [BookEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}

fun Book.toEntity() = BookEntity(
    id, title, isbn, authors, categoryId ?: 0, categoryName.orEmpty(), publisherName.orEmpty(), publicationYear ?: 0,
    edition.orEmpty(), description.orEmpty(), totalCopies, availableCopies, borrowedCopies, coverImage.orEmpty(), fileName.orEmpty(),
    fileType.orEmpty(), hasFile,
)

fun BookEntity.toBook() = Book(
    id = id, title = title, isbn = isbn, publisherName = publisherName.ifBlank { null }, categoryId = categoryId, categoryName = categoryName,
    publicationYear = publicationYear.takeIf { it > 0 }, edition = edition.ifBlank { null }, description = description.ifBlank { null },
    totalCopies = totalCopies, availableCopies = availableCopies, borrowedCopies = borrowedCopies, coverImage = coverImage.ifBlank { null },
    fileName = fileName.ifBlank { null }, fileType = fileType.ifBlank { null }, hasFile = hasFile, authors = authors,
)
