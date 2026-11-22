<?php
class Fine
{
    private static function db(): PDO { return Database::pdo(); }

    /** Fine = overdue days x daily rate. Creates/refreshes fine rows for every book that is currently overdue. */
    public static function syncOverdue(): void
    {
        $rate = (float) Setting::get('daily_fine_rate');
        $today = date('Y-m-d');
        $st = self::db()->prepare("SELECT id, member_id, DATEDIFF(?, due_date) AS days FROM borrowings WHERE status = 'issued' AND due_date < ?");
        $st->execute([$today, $today]);
        $up = self::db()->prepare("INSERT INTO fines (borrowing_id, member_id, overdue_days, daily_rate, amount) VALUES (?,?,?,?,?)
            ON DUPLICATE KEY UPDATE overdue_days = VALUES(overdue_days), daily_rate = VALUES(daily_rate), amount = VALUES(amount),
            status = IF(paid_amount >= amount, 'paid', IF(paid_amount > 0, 'partial', 'unpaid'))");
        foreach ($st->fetchAll() as $r) $up->execute([$r['id'], $r['member_id'], $r['days'], $rate, $r['days'] * $rate]);
    }

    /** Called inside the return transaction. */
    public static function finalizeOnReturn(int $borrowingId, int $memberId, int $days): ?array
    {
        if ($days <= 0) return null;
        $rate = (float) Setting::get('daily_fine_rate');
        self::db()->prepare("INSERT INTO fines (borrowing_id, member_id, overdue_days, daily_rate, amount) VALUES (?,?,?,?,?)
            ON DUPLICATE KEY UPDATE overdue_days = VALUES(overdue_days), daily_rate = VALUES(daily_rate), amount = VALUES(amount),
            status = IF(paid_amount >= amount, 'paid', IF(paid_amount > 0, 'partial', 'unpaid'))")
            ->execute([$borrowingId, $memberId, $days, $rate, $days * $rate]);
        $st = self::db()->prepare('SELECT id FROM fines WHERE borrowing_id = ?');
        $st->execute([$borrowingId]);
        return self::find((int) $st->fetchColumn());
    }

    private const SELECT = "SELECT f.id, f.borrowing_id, f.member_id, m.full_name AS member_name, m.member_code, b.title AS book_title,
        br.due_date, br.return_date, f.overdue_days, f.daily_rate, f.amount, f.paid_amount, (f.amount - f.paid_amount) AS balance,
        f.status, f.paid_at, f.created_at
        FROM fines f JOIN borrowings br ON br.id = f.borrowing_id JOIN books b ON b.id = br.book_id JOIN members m ON m.id = f.member_id";

    public static function list(array $f, int $limit, int $offset): array
    {
        $w = []; $a = [];
        if (!empty($f['status'])) { $w[] = $f['status'] === 'unpaid' ? "f.status <> 'paid'" : 'f.status = ?'; if ($f['status'] !== 'unpaid') $a[] = $f['status']; }
        if (!empty($f['member_id'])) { $w[] = 'f.member_id = ?'; $a[] = (int) $f['member_id']; }
        if (!empty($f['from'])) { $w[] = 'DATE(f.created_at) >= ?'; $a[] = $f['from']; }
        if (!empty($f['to'])) { $w[] = 'DATE(f.created_at) <= ?'; $a[] = $f['to']; }
        if (!empty($f['search'])) { $w[] = '(m.full_name LIKE ? OR m.member_code LIKE ? OR b.title LIKE ?)'; $l = Request::like($f['search']); array_push($a, $l, $l, $l); }
        $where = $w ? 'WHERE ' . implode(' AND ', $w) : '';
        $st = self::db()->prepare("SELECT COUNT(*) FROM fines f JOIN borrowings br ON br.id = f.borrowing_id JOIN books b ON b.id = br.book_id JOIN members m ON m.id = f.member_id $where");
        $st->execute($a);
        $total = (int) $st->fetchColumn();
        $st = self::db()->prepare(self::SELECT . " $where ORDER BY f.created_at DESC, f.id DESC LIMIT $limit OFFSET $offset");
        $st->execute($a);
        $items = array_map([self::class, 'cast'], $st->fetchAll());
        $sum = self::db()->prepare("SELECT COALESCE(SUM(CASE WHEN f.status <> 'paid' THEN f.amount - f.paid_amount ELSE 0 END),0) AS outstanding, COALESCE(SUM(f.paid_amount),0) AS collected
            FROM fines f JOIN borrowings br ON br.id = f.borrowing_id JOIN books b ON b.id = br.book_id JOIN members m ON m.id = f.member_id $where");
        $sum->execute($a);
        $totals = $sum->fetch();
        return [$items, $total, ['outstanding' => (float) $totals['outstanding'], 'collected' => (float) $totals['collected']]];
    }

    public static function find(int $id): ?array
    {
        $st = self::db()->prepare(self::SELECT . ' WHERE f.id = ?');
        $st->execute([$id]);
        $r = $st->fetch();
        return $r ? self::cast($r) : null;
    }

    /** Records a payment inside a transaction. Returns the updated fine or an error string. */
    public static function pay(int $fineId, float $amount, string $method, ?string $note, int $userId)
    {
        $db = self::db();
        $db->beginTransaction();
        try {
            $st = $db->prepare('SELECT amount, paid_amount FROM fines WHERE id = ? FOR UPDATE');
            $st->execute([$fineId]);
            $f = $st->fetch();
            if (!$f) { $db->rollBack(); return 'Fine not found'; }
            $balance = round((float) $f['amount'] - (float) $f['paid_amount'], 2);
            if ($balance <= 0) { $db->rollBack(); return 'This fine is already fully paid'; }
            if ($amount <= 0 || $amount > $balance + 0.001) { $db->rollBack(); return 'Payment must be between 0.01 and ' . number_format($balance, 2); }
            $now = date('Y-m-d H:i:s');
            $db->prepare('INSERT INTO fine_payments (fine_id, amount, method, received_by, paid_at, note) VALUES (?,?,?,?,?,?)')->execute([$fineId, $amount, $method, $userId, $now, $note]);
            $paid = round((float) $f['paid_amount'] + $amount, 2);
            $full = $paid >= (float) $f['amount'];
            $db->prepare('UPDATE fines SET paid_amount = ?, status = ?, paid_at = ? WHERE id = ?')->execute([$paid, $full ? 'paid' : 'partial', $now, $fineId]);
            $db->commit();
        } catch (Throwable $e) { $db->rollBack(); throw $e; }
        return self::find($fineId);
    }

    private static function cast(array $r): array
    {
        foreach (['id', 'borrowing_id', 'member_id', 'overdue_days'] as $k) $r[$k] = (int) $r[$k];
        foreach (['daily_rate', 'amount', 'paid_amount', 'balance'] as $k) $r[$k] = (float) $r[$k];
        return $r;
    }
}
