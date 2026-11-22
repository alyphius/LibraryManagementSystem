<?php
class Book
{
    private static function db(): PDO { return Database::pdo(); }

    private const SELECT = "SELECT b.id, b.title, b.isbn, b.publisher_id, p.name AS publisher_name, b.category_id, c.name AS category_name,
        b.publication_year, b.edition, b.description, b.total_copies, b.available_copies, b.borrowed_copies,
        b.cover_image, b.file_name, b.file_type, (b.file_path IS NOT NULL) AS has_file,
        (SELECT GROUP_CONCAT(a.name ORDER BY a.name SEPARATOR ', ') FROM book_authors ba JOIN authors a ON a.id = ba.author_id WHERE ba.book_id = b.id) AS authors,
        (SELECT GROUP_CONCAT(ba.author_id) FROM book_authors ba WHERE ba.book_id = b.id) AS author_ids
        FROM books b LEFT JOIN categories c ON c.id = b.category_id LEFT JOIN publishers p ON p.id = b.publisher_id";

    /** Server-side search + filter + pagination. @return array [items, total] */
    public static function list(array $f, int $limit, int $offset): array
    {
        $w = []; $a = [];
        if (!empty($f['search'])) {
            $l = Request::like($f['search']);
            $w[] = '(b.title LIKE ? OR b.isbn LIKE ? OR c.name LIKE ? OR p.name LIKE ? OR EXISTS (SELECT 1 FROM book_authors ba JOIN authors a ON a.id = ba.author_id WHERE ba.book_id = b.id AND a.name LIKE ?))';
            array_push($a, $l, $l, $l, $l, $l);
        }
        if (!empty($f['category_id'])) { $w[] = 'b.category_id = ?'; $a[] = (int) $f['category_id']; }
        if (!empty($f['publisher_id'])) { $w[] = 'b.publisher_id = ?'; $a[] = (int) $f['publisher_id']; }
        if (!empty($f['author_id'])) { $w[] = 'EXISTS (SELECT 1 FROM book_authors ba WHERE ba.book_id = b.id AND ba.author_id = ?)'; $a[] = (int) $f['author_id']; }
        if (!empty($f['available'])) $w[] = 'b.available_copies > 0';
        $where = $w ? 'WHERE ' . implode(' AND ', $w) : '';

        $st = self::db()->prepare("SELECT COUNT(*) FROM books b LEFT JOIN categories c ON c.id = b.category_id LEFT JOIN publishers p ON p.id = b.publisher_id $where");
        $st->execute($a);
        $total = (int) $st->fetchColumn();
        $st = self::db()->prepare(self::SELECT . " $where ORDER BY b.title LIMIT $limit OFFSET $offset");
        $st->execute($a);
        return [array_map([self::class, 'cast'], $st->fetchAll()), $total];
    }

    public static function find(int $id): ?array
    {
        $st = self::db()->prepare(self::SELECT . ' WHERE b.id = ?');
        $st->execute([$id]);
        $r = $st->fetch();
        return $r ? self::cast($r) : null;
    }

    public static function raw(int $id): ?array
    {
        $st = self::db()->prepare('SELECT * FROM books WHERE id = ?');
        $st->execute([$id]);
        return $st->fetch() ?: null;
    }

    public static function create(array $d): int
    {
        $total = (int) $d['total_copies'];
        self::db()->prepare('INSERT INTO books (title, isbn, publisher_id, category_id, publication_year, edition, description, total_copies, available_copies, borrowed_copies) VALUES (?,?,?,?,?,?,?,?,?,0)')
            ->execute([trim($d['title']), self::isbn($d['isbn']), ($d['publisher_id'] ?? null) ?: null, (int) $d['category_id'],
                       ($d['publication_year'] ?? '') !== '' ? (int) $d['publication_year'] : null, ($d['edition'] ?? '') ?: null, ($d['description'] ?? '') ?: null, $total, $total]);
        $id = (int) self::db()->lastInsertId();
        self::setAuthors($id, $d['author_ids'] ?? []);
        return $id;
    }

    public static function update(int $id, array $d, int $borrowed): void
    {
        $total = (int) $d['total_copies'];
        self::db()->prepare('UPDATE books SET title=?, isbn=?, publisher_id=?, category_id=?, publication_year=?, edition=?, description=?, total_copies=?, available_copies=? WHERE id=?')
            ->execute([trim($d['title']), self::isbn($d['isbn']), ($d['publisher_id'] ?? null) ?: null, (int) $d['category_id'],
                       ($d['publication_year'] ?? '') !== '' ? (int) $d['publication_year'] : null, ($d['edition'] ?? '') ?: null, ($d['description'] ?? '') ?: null,
                       $total, $total - $borrowed, $id]);
        if (array_key_exists('author_ids', $d)) self::setAuthors($id, $d['author_ids'] ?? []);
    }

    public static function setAuthors(int $bookId, $ids): void
    {
        self::db()->prepare('DELETE FROM book_authors WHERE book_id = ?')->execute([$bookId]);
        $st = self::db()->prepare('INSERT IGNORE INTO book_authors (book_id, author_id) VALUES (?, ?)');
        foreach (array_unique(array_map('intval', (array) $ids)) as $aid) if ($aid > 0) $st->execute([$bookId, $aid]);
    }

    public static function delete(int $id): void { self::db()->prepare('DELETE FROM books WHERE id = ?')->execute([$id]); }

    public static function setCover(int $id, string $path): void { self::db()->prepare('UPDATE books SET cover_image = ? WHERE id = ?')->execute([$path, $id]); }

    public static function setFile(int $id, string $path, string $name, string $type): void
    {
        self::db()->prepare('UPDATE books SET file_path = ?, file_name = ?, file_type = ? WHERE id = ?')->execute([$path, $name, $type, $id]);
    }

    public static function isbn(string $v): string { return strtoupper(preg_replace('/[\s-]/', '', $v)); }

    private static function cast(array $r): array
    {
        foreach (['id', 'publisher_id', 'category_id', 'publication_year', 'total_copies', 'available_copies', 'borrowed_copies'] as $k) $r[$k] = $r[$k] !== null ? (int) $r[$k] : null;
        $r['has_file'] = (bool) $r['has_file'];
        $r['author_ids'] = $r['author_ids'] ? array_map('intval', explode(',', $r['author_ids'])) : [];
        $r['authors'] = $r['authors'] ?? '';
        return $r;
    }
}
