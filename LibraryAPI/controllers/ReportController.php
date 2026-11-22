<?php
class ReportController
{
    private function one(string $sql, array $a = []) { $st = Database::pdo()->prepare($sql); $st->execute($a); return $st->fetchColumn(); }
    private function all(string $sql, array $a = []): array { $st = Database::pdo()->prepare($sql); $st->execute($a); return $st->fetchAll(); }

    public function summary($user, $p): void
    {
        Fine::syncOverdue();
        $from = Request::query('from'); $to = Request::query('to'); $cat = (int) Request::query('category_id', 0);
        $v = new Validator(['from' => $from, 'to' => $to]);
        $v->date('from', false)->date('to', false)->validate();
        if ($from && $to && $from > $to) Response::error('The start date must be before the end date', 422);

        $today = date('Y-m-d');
        // Borrowing-activity filter (date on issue_date, category via book)
        $bw = ['1=1']; $ba = [];
        if ($from) { $bw[] = 'br.issue_date >= ?'; $ba[] = $from; }
        if ($to)   { $bw[] = 'br.issue_date <= ?'; $ba[] = $to; }
        if ($cat)  { $bw[] = 'b.category_id = ?'; $ba[] = $cat; }
        $bwhere = implode(' AND ', $bw);
        $join = 'FROM borrowings br JOIN books b ON b.id = br.book_id';

        $bookWhere = $cat ? 'WHERE category_id = ' . $cat : '';
        $fw = ['1=1']; $fa = [];
        if ($from) { $fw[] = 'DATE(f.created_at) >= ?'; $fa[] = $from; }
        if ($to)   { $fw[] = 'DATE(f.created_at) <= ?'; $fa[] = $to; }
        if ($cat)  { $fw[] = 'b.category_id = ?'; $fa[] = $cat; }
        $fjoin = 'FROM fines f JOIN borrowings br ON br.id = f.borrowing_id JOIN books b ON b.id = br.book_id';
        $fwhere = implode(' AND ', $fw);

        $mw = ['1=1']; $ma = [];
        if ($from) { $mw[] = 'registered_at >= ?'; $ma[] = $from; }
        if ($to)   { $mw[] = 'registered_at <= ?'; $ma[] = $to; }

        $byCat = $this->all("SELECT c.name AS label, COUNT(br.id) AS value FROM categories c
            LEFT JOIN books b ON b.category_id = c.id LEFT JOIN borrowings br ON br.book_id = b.id" . ($from ? ' AND br.issue_date >= ' . Database::pdo()->quote($from) : '') . ($to ? ' AND br.issue_date <= ' . Database::pdo()->quote($to) : '') . ($cat ? " WHERE c.id = $cat" : '') . "
            GROUP BY c.id, c.name ORDER BY value DESC, c.name");
        $trend = $this->all("SELECT DATE_FORMAT(br.issue_date, '%Y-%m-%d') AS label, COUNT(*) AS value $join WHERE $bwhere GROUP BY br.issue_date ORDER BY br.issue_date DESC LIMIT 14", $ba);

        Response::success([
            'total_titles' => (int) $this->one("SELECT COUNT(*) FROM books $bookWhere"),
            'total_copies' => (int) $this->one("SELECT COALESCE(SUM(total_copies),0) FROM books $bookWhere"),
            'available_copies' => (int) $this->one("SELECT COALESCE(SUM(available_copies),0) FROM books $bookWhere"),
            'borrowed_copies' => (int) $this->one("SELECT COALESCE(SUM(borrowed_copies),0) FROM books $bookWhere"),
            'overdue_books' => (int) $this->one("SELECT COUNT(*) $join WHERE br.status='issued' AND br.due_date < ?" . ($cat ? ' AND b.category_id = ' . $cat : ''), [$today]),
            'registered_members' => (int) $this->one('SELECT COUNT(*) FROM members WHERE ' . implode(' AND ', $mw), $ma),
            'borrowing_activities' => (int) $this->one("SELECT COUNT(*) $join WHERE $bwhere", $ba),
            'returned_books' => (int) $this->one("SELECT COUNT(*) $join WHERE $bwhere AND br.status='returned'", $ba),
            'unpaid_fines' => (float) $this->one("SELECT COALESCE(SUM(f.amount - f.paid_amount),0) $fjoin WHERE $fwhere AND f.status <> 'paid'", $fa),
            'collected_fines' => (float) $this->one("SELECT COALESCE(SUM(f.paid_amount),0) $fjoin WHERE $fwhere", $fa),
            'borrowings_by_category' => array_map(fn($r) => ['label' => $r['label'], 'value' => (float) $r['value']], $byCat),
            'borrowings_by_day' => array_map(fn($r) => ['label' => $r['label'], 'value' => (float) $r['value']], array_reverse($trend)),
        ], 'Report generated successfully');
    }
}
