<?php
class DashboardController
{
    private function one(string $sql, array $a = []) { $st = Database::pdo()->prepare($sql); $st->execute($a); return $st->fetchColumn(); }

    public function index($user, $p): void
    {
        Fine::syncOverdue();
        $today = date('Y-m-d');
        if (!RoleMiddleware::isStaff($user)) { $this->member($user, $today); return; }

        [$recent] = Borrowing::list([], 6, 0);
        [$overdue] = Borrowing::list(['status' => 'overdue'], 5, 0);
        $pop = Database::pdo()->query("SELECT b.id, b.title, c.name AS category_name, COUNT(br.id) AS borrow_count
            FROM books b JOIN borrowings br ON br.book_id = b.id LEFT JOIN categories c ON c.id = b.category_id
            GROUP BY b.id, b.title, c.name ORDER BY borrow_count DESC, b.title LIMIT 5")->fetchAll();
        Response::success([
            'role' => $user['role'],
            'total_titles' => (int) $this->one('SELECT COUNT(*) FROM books'),
            'total_copies' => (int) $this->one('SELECT COALESCE(SUM(total_copies),0) FROM books'),
            'available_copies' => (int) $this->one('SELECT COALESCE(SUM(available_copies),0) FROM books'),
            'borrowed_copies' => (int) $this->one('SELECT COALESCE(SUM(borrowed_copies),0) FROM books'),
            'overdue_books' => (int) $this->one("SELECT COUNT(*) FROM borrowings WHERE status='issued' AND due_date < ?", [$today]),
            'total_members' => (int) $this->one('SELECT COUNT(*) FROM members'),
            'outstanding_fines' => (float) $this->one("SELECT COALESCE(SUM(amount - paid_amount),0) FROM fines WHERE status <> 'paid'"),
            'collected_fines' => (float) $this->one('SELECT COALESCE(SUM(amount),0) FROM fine_payments'),
            'recent_borrowings' => $recent, 'overdue_list' => $overdue,
            'popular_books' => array_map(fn($r) => ['id' => (int) $r['id'], 'title' => $r['title'], 'category_name' => $r['category_name'], 'borrow_count' => (int) $r['borrow_count']], $pop),
        ], 'Dashboard retrieved successfully');
    }

    private function member(array $user, string $today): void
    {
        $mid = (int) $user['member_id'];
        [$recent] = Borrowing::list(['member_id' => $mid], 6, 0);
        [$overdue] = Borrowing::list(['member_id' => $mid, 'status' => 'overdue'], 5, 0);
        $pop = Database::pdo()->query("SELECT b.id, b.title, c.name AS category_name, COUNT(br.id) AS borrow_count
            FROM books b JOIN borrowings br ON br.book_id = b.id LEFT JOIN categories c ON c.id = b.category_id
            GROUP BY b.id, b.title, c.name ORDER BY borrow_count DESC, b.title LIMIT 5")->fetchAll();
        Response::success([
            'role' => 'member',
            'total_titles' => (int) $this->one('SELECT COUNT(*) FROM books'),
            'total_copies' => (int) $this->one('SELECT COALESCE(SUM(total_copies),0) FROM books'),
            'available_copies' => (int) $this->one('SELECT COALESCE(SUM(available_copies),0) FROM books'),
            'borrowed_copies' => (int) $this->one("SELECT COUNT(*) FROM borrowings WHERE member_id=? AND status='issued'", [$mid]),
            'overdue_books' => (int) $this->one("SELECT COUNT(*) FROM borrowings WHERE member_id=? AND status='issued' AND due_date < ?", [$mid, $today]),
            'total_members' => 0,
            'outstanding_fines' => (float) $this->one("SELECT COALESCE(SUM(amount - paid_amount),0) FROM fines WHERE member_id=? AND status <> 'paid'", [$mid]),
            'collected_fines' => (float) $this->one('SELECT COALESCE(SUM(paid_amount),0) FROM fines WHERE member_id=?', [$mid]),
            'recent_borrowings' => $recent, 'overdue_list' => $overdue,
            'popular_books' => array_map(fn($r) => ['id' => (int) $r['id'], 'title' => $r['title'], 'category_name' => $r['category_name'], 'borrow_count' => (int) $r['borrow_count']], $pop),
        ], 'Dashboard retrieved successfully');
    }
}
