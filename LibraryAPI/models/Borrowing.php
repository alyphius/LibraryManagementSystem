<?php
class Borrowing
{
    private static function db(): PDO { return Database::pdo(); }

    private static function select(): string
    {
        $t = self::db()->quote(date('Y-m-d'));
        return "SELECT br.id, br.book_id, b.title AS book_title, b.isbn, br.member_id, m.full_name AS member_name, m.member_code,
            br.issue_date, br.due_date, br.return_date, br.status, br.return_status, br.notes,
            CASE WHEN br.status = 'returned' THEN 'returned' WHEN br.due_date < $t THEN 'overdue' ELSE 'issued' END AS display_status,
            CASE WHEN br.status = 'issued' AND br.due_date < $t THEN DATEDIFF($t, br.due_date)
                 WHEN br.return_date IS NOT NULL AND br.return_date > br.due_date THEN DATEDIFF(br.return_date, br.due_date) ELSE 0 END AS overdue_days,
            iu.full_name AS issued_by_name, ru.full_name AS returned_by_name,
            f.amount AS fine_amount, f.paid_amount AS fine_paid, f.status AS fine_status
            FROM borrowings br
            JOIN books b ON b.id = br.book_id JOIN members m ON m.id = br.member_id
            JOIN users iu ON iu.id = br.issued_by LEFT JOIN users ru ON ru.id = br.returned_by
            LEFT JOIN fines f ON f.borrowing_id = br.id";
    }

    public static function list(array $f, int $limit, int $offset): array
    {
        $t = date('Y-m-d');
        $w = []; $a = [];
        switch ($f['status'] ?? '') {
            case 'issued':   $w[] = "br.status = 'issued' AND br.due_date >= '$t'"; break;
            case 'overdue':  $w[] = "br.status = 'issued' AND br.due_date < '$t'"; break;
            case 'returned': $w[] = "br.status = 'returned'"; break;
            case 'active':   $w[] = "br.status = 'issued'"; break;
        }
        if (!empty($f['member_id'])) { $w[] = 'br.member_id = ?'; $a[] = (int) $f['member_id']; }
        if (!empty($f['book_id'])) { $w[] = 'br.book_id = ?'; $a[] = (int) $f['book_id']; }
        if (!empty($f['from'])) { $w[] = 'br.issue_date >= ?'; $a[] = $f['from']; }
        if (!empty($f['to'])) { $w[] = 'br.issue_date <= ?'; $a[] = $f['to']; }
        if (!empty($f['search'])) { $w[] = '(b.title LIKE ? OR m.full_name LIKE ? OR m.member_code LIKE ?)'; $l = Request::like($f['search']); array_push($a, $l, $l, $l); }
        $where = $w ? 'WHERE ' . implode(' AND ', $w) : '';
        $st = self::db()->prepare("SELECT COUNT(*) FROM borrowings br JOIN books b ON b.id = br.book_id JOIN members m ON m.id = br.member_id $where");
        $st->execute($a);
        $total = (int) $st->fetchColumn();
        $st = self::db()->prepare(self::select() . " $where ORDER BY br.issue_date DESC, br.id DESC LIMIT $limit OFFSET $offset");
        $st->execute($a);
        return [array_map([self::class, 'cast'], $st->fetchAll()), $total];
    }

    public static function find(int $id): ?array
    {
        $st = self::db()->prepare(self::select() . ' WHERE br.id = ?');
        $st->execute([$id]);
        $r = $st->fetch();
        return $r ? self::cast($r) : null;
    }

    /** Transaction-safe issue. Returns the new borrowing or an error string. */
    public static function issue(int $bookId, int $memberId, string $dueDate, int $librarianId, ?string $notes)
    {
        $db = self::db();
        $db->beginTransaction();
        try {
            $st = $db->prepare('SELECT id, title, available_copies FROM books WHERE id = ? FOR UPDATE');
            $st->execute([$bookId]);
            $book = $st->fetch();
            if (!$book) { $db->rollBack(); return ['Book not found', 404]; }
            if ((int) $book['available_copies'] < 1) { $db->rollBack(); return ['No copies of "' . $book['title'] . '" are currently available', 409]; }

            $st = $db->prepare('SELECT status FROM members WHERE id = ? FOR UPDATE');
            $st->execute([$memberId]);
            $mem = $st->fetch();
            if (!$mem) { $db->rollBack(); return ['Member not found', 404]; }
            if ($mem['status'] !== 'active') { $db->rollBack(); return ['Member is not eligible: membership is ' . $mem['status'], 409]; }

            $st = $db->prepare("SELECT COUNT(*) FROM borrowings WHERE member_id = ? AND status = 'issued'");
            $st->execute([$memberId]);
            $max = (int) Setting::get('max_books_per_member');
            if ((int) $st->fetchColumn() >= $max) { $db->rollBack(); return ["Member has reached the limit of $max borrowed books", 409]; }

            $st = $db->prepare("SELECT COUNT(*) FROM borrowings WHERE member_id = ? AND book_id = ? AND status = 'issued'");
            $st->execute([$memberId, $bookId]);
            if ((int) $st->fetchColumn() > 0) { $db->rollBack(); return ['Member already has this book', 409]; }

            $st = $db->prepare("SELECT COALESCE(SUM(amount - paid_amount),0) FROM fines WHERE member_id = ? AND status <> 'paid'");
            $st->execute([$memberId]);
            $limit = (float) Setting::get('fine_block_limit');
            if ((float) $st->fetchColumn() >= $limit && $limit > 0) { $db->rollBack(); return ['Member has unpaid fines of ' . number_format($limit, 2) . ' or more. Fines must be paid first', 409]; }

            $db->prepare('INSERT INTO borrowings (book_id, member_id, issue_date, due_date, issued_by, status, notes) VALUES (?,?,?,?,?,?,?)')
               ->execute([$bookId, $memberId, date('Y-m-d'), $dueDate, $librarianId, 'issued', $notes ?: null]);
            $id = (int) $db->lastInsertId();
            $db->prepare('UPDATE books SET available_copies = available_copies - 1, borrowed_copies = borrowed_copies + 1 WHERE id = ?')->execute([$bookId]);
            $db->commit();
            return $id;
        } catch (Throwable $e) { $db->rollBack(); throw $e; }
    }

    /** Transaction-safe return. Returns [borrowing, fine|null] or [error, code]. */
    public static function giveBack(int $borrowingId, int $librarianId)
    {
        $db = self::db();
        $db->beginTransaction();
        try {
            $st = $db->prepare('SELECT id, book_id, member_id, due_date, status FROM borrowings WHERE id = ? FOR UPDATE');
            $st->execute([$borrowingId]);
            $b = $st->fetch();
            if (!$b) { $db->rollBack(); return ['Borrowing record not found', 404]; }
            if ($b['status'] === 'returned') { $db->rollBack(); return ['This book was already returned', 409]; }

            $today = date('Y-m-d');
            $days = max(0, (int) (new DateTime($b['due_date']))->diff(new DateTime($today))->format('%r%a'));
            $db->prepare("UPDATE borrowings SET status='returned', return_date=?, returned_by=?, return_status=? WHERE id=?")
               ->execute([$today, $librarianId, $days > 0 ? 'late' : 'on_time', $borrowingId]);
            $db->prepare('SELECT 1 FROM books WHERE id = ? FOR UPDATE')->execute([$b['book_id']]);
            $db->prepare('UPDATE books SET available_copies = available_copies + 1, borrowed_copies = GREATEST(borrowed_copies - 1, 0) WHERE id = ?')->execute([$b['book_id']]);
            $fine = Fine::finalizeOnReturn($borrowingId, (int) $b['member_id'], $days);
            $db->commit();
            return [self::find($borrowingId), $fine];
        } catch (Throwable $e) { $db->rollBack(); throw $e; }
    }

    private static function cast(array $r): array
    {
        foreach (['id', 'book_id', 'member_id', 'overdue_days'] as $k) $r[$k] = (int) $r[$k];
        foreach (['fine_amount', 'fine_paid'] as $k) $r[$k] = $r[$k] !== null ? (float) $r[$k] : 0.0;
        $r['fine_status'] = $r['fine_status'] ?? 'none';
        return $r;
    }
}
