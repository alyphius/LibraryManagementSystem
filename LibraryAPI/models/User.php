<?php
class User
{
    private static function db(): PDO { return Database::pdo(); }
    private const SELECT = "SELECT u.id, u.full_name, u.email, u.phone, u.profile_photo, u.status, r.name AS role, u.created_at,
        m.id AS member_id, m.member_code, m.department_id, d.name AS department, m.address, m.status AS member_status
        FROM users u JOIN roles r ON r.id = u.role_id
        LEFT JOIN members m ON m.user_id = u.id LEFT JOIN departments d ON d.id = m.department_id";

    public static function findAuthByEmail(string $email): ?array
    {
        $st = self::db()->prepare('SELECT u.id, u.password_hash, u.status FROM users u WHERE u.email = ?');
        $st->execute([$email]);
        return $st->fetch() ?: null;
    }

    public static function profile(int $id): ?array
    {
        $st = self::db()->prepare(self::SELECT . ' WHERE u.id = ?');
        $st->execute([$id]);
        $u = $st->fetch();
        return $u ? self::cast($u) : null;
    }

    public static function staff(?string $role = null): array
    {
        $sql = self::SELECT . " WHERE r.name IN ('admin','librarian')" . ($role ? ' AND r.name = ?' : '') . ' ORDER BY u.full_name';
        $st = self::db()->prepare($sql);
        $st->execute($role ? [$role] : []);
        return array_map([self::class, 'cast'], $st->fetchAll());
    }

    public static function roleId(string $name): int
    {
        $st = self::db()->prepare('SELECT id FROM roles WHERE name = ?');
        $st->execute([$name]);
        return (int) $st->fetchColumn();
    }

    public static function create(string $role, string $name, string $email, ?string $phone, string $password, string $status = 'active'): int
    {
        self::db()->prepare('INSERT INTO users (role_id, full_name, email, phone, password_hash, status) VALUES (?,?,?,?,?,?)')
            ->execute([self::roleId($role), $name, $email, $phone ?: null, password_hash($password, PASSWORD_DEFAULT), $status]);
        return (int) self::db()->lastInsertId();
    }

    public static function updateBasic(int $id, string $name, string $email, ?string $phone): void
    {
        self::db()->prepare('UPDATE users SET full_name = ?, email = ?, phone = ? WHERE id = ?')->execute([$name, $email, $phone ?: null, $id]);
    }

    public static function setPassword(int $id, string $password): void
    {
        self::db()->prepare('UPDATE users SET password_hash = ? WHERE id = ?')->execute([password_hash($password, PASSWORD_DEFAULT), $id]);
        self::revokeAll($id);
    }

    public static function passwordHash(int $id): string
    {
        $st = self::db()->prepare('SELECT password_hash FROM users WHERE id = ?');
        $st->execute([$id]);
        return (string) $st->fetchColumn();
    }

    public static function delete(int $id): void { self::db()->prepare('DELETE FROM users WHERE id = ?')->execute([$id]); }

    // ---- tokens
    public static function issueToken(int $userId, bool $remember): array
    {
        $cfg = Database::config();
        $token = bin2hex(random_bytes(32));
        $expires = $remember ? date('Y-m-d H:i:s', strtotime('+' . $cfg['remember_ttl_days'] . ' days')) : date('Y-m-d H:i:s', strtotime('+' . $cfg['token_ttl_hours'] . ' hours'));
        self::db()->prepare('INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?,?,?)')->execute([$userId, hash('sha256', $token), $expires]);
        self::db()->prepare('DELETE FROM api_tokens WHERE expires_at < ? OR revoked_at IS NOT NULL')->execute([date('Y-m-d H:i:s', strtotime('-1 day'))]);
        return [$token, $expires];
    }
    public static function revokeToken(int $tokenId): void
    {
        self::db()->prepare('UPDATE api_tokens SET revoked_at = ? WHERE id = ?')->execute([date('Y-m-d H:i:s'), $tokenId]);
    }
    public static function revokeAll(int $userId): void
    {
        self::db()->prepare('UPDATE api_tokens SET revoked_at = ? WHERE user_id = ? AND revoked_at IS NULL')->execute([date('Y-m-d H:i:s'), $userId]);
    }

    private static function cast(array $u): array
    {
        foreach (['id', 'member_id', 'department_id'] as $k) $u[$k] = isset($u[$k]) ? (int) $u[$k] : null;
        return $u;
    }
}
