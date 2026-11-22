<?php
class Setting
{
    private const DEFAULTS = ['daily_fine_rate' => '2.00', 'loan_days' => '14', 'max_books_per_member' => '3', 'fine_block_limit' => '50.00'];

    public static function all(): array
    {
        $out = self::DEFAULTS;
        foreach (Database::pdo()->query('SELECT key_name, value FROM settings') as $r) $out[$r['key_name']] = $r['value'];
        return $out;
    }
    public static function get(string $key): string { return self::all()[$key] ?? ''; }
    public static function set(string $key, string $value): void
    {
        Database::pdo()->prepare('INSERT INTO settings (key_name, value) VALUES (?, ?) ON DUPLICATE KEY UPDATE value = VALUES(value)')->execute([$key, $value]);
    }
    public static function keys(): array { return array_keys(self::DEFAULTS); }
}
