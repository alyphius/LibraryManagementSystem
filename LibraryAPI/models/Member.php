<?php
class Member
{
    private static function db(): PDO { return Database::pdo(); }
    private const SELECT = "SELECT m.id, m.user_id, m.member_code, m.full_name, m.department_id, d.name AS department, m.email, m.phone, m.address,
        m.status, m.registered_at,
        (SELECT COUNT(*) FROM borrowings b WHERE b.member_id = m.id AND b.status = 'issued') AS active_borrowings,
        (SELECT COALESCE(SUM(f.amount - f.paid_amount), 0) FROM fines f WHERE f.member_id = m.id AND f.status <> 'paid') AS outstanding_fines
        FROM members m LEFT JOIN departments d ON d.id = m.department_id";

    public static function list(?string $search, ?string $status, ?int $dept, int $limit, int $offset): array
    {
        [$where, $args] = self::filters($search, $status, $dept);
        $st = self::db()->prepare("SELECT COUNT(*) FROM members m $where");
        $st->execute($args);
        $total = (int) $st->fetchColumn();
        $st = self::db()->prepare(self::SELECT . " $where ORDER BY m.full_name LIMIT $limit OFFSET $offset");
        $st->execute($args);
        return [array_map([self::class, 'cast'], $st->fetchAll()), $total];
    }

    private static function filters(?string $search, ?string $status, ?int $dept): array
    {
        $w = []; $a = [];
        if ($search) { $w[] = '(m.full_name LIKE ? OR m.member_code LIKE ? OR m.email LIKE ? OR m.phone LIKE ?)'; $l = Request::like($search); array_push($a, $l, $l, $l, $l); }
        if ($status) { $w[] = 'm.status = ?'; $a[] = $status; }
        if ($dept) { $w[] = 'm.department_id = ?'; $a[] = $dept; }
        return [$w ? 'WHERE ' . implode(' AND ', $w) : '', $a];
    }

    public static function find(int $id): ?array
    {
        $st = self::db()->prepare(self::SELECT . ' WHERE m.id = ?');
        $st->execute([$id]);
        $r = $st->fetch();
        return $r ? self::cast($r) : null;
    }

    public static function create(array $d, ?int $userId): int
    {
        self::db()->prepare('INSERT INTO members (user_id, member_code, full_name, department_id, email, phone, address, status, registered_at) VALUES (?,?,?,?,?,?,?,?,?)')
            ->execute([$userId, trim($d['member_code']), trim($d['full_name']), ($d['department_id'] ?? null) ?: null, trim($d['email']),
                       ($d['phone'] ?? '') ?: null, ($d['address'] ?? '') ?: null, $d['status'] ?? 'active', date('Y-m-d')]);
        return (int) self::db()->lastInsertId();
    }

    public static function update(int $id, array $d): void
    {
        self::db()->prepare('UPDATE members SET member_code = ?, full_name = ?, department_id = ?, email = ?, phone = ?, address = ?, status = ? WHERE id = ?')
            ->execute([trim($d['member_code']), trim($d['full_name']), ($d['department_id'] ?? null) ?: null, trim($d['email']),
                       ($d['phone'] ?? '') ?: null, ($d['address'] ?? '') ?: null, $d['status'] ?? 'active', $id]);
    }

    public static function delete(int $id): void { self::db()->prepare('DELETE FROM members WHERE id = ?')->execute([$id]); }

    public static function departments(): array { return self::db()->query('SELECT id, name FROM departments ORDER BY name')->fetchAll(); }

    public static function nextCode(): string
    {
        return 'MEM-' . str_pad((string) ((int) self::db()->query('SELECT COALESCE(MAX(id),0)+1 FROM members')->fetchColumn()), 4, '0', STR_PAD_LEFT);
    }

    private static function cast(array $r): array
    {
        foreach (['id', 'user_id', 'department_id', 'active_borrowings'] as $k) $r[$k] = isset($r[$k]) ? (int) $r[$k] : null;
        $r['outstanding_fines'] = (float) $r['outstanding_fines'];
        return $r;
    }
}
