<?php
/** Small active-record style base for simple tables (categories, authors, publishers). */
abstract class BaseModel
{
    protected static string $table;
    protected static array $fillable = [];
    protected static string $listSql;          // SELECT ... FROM table x
    protected static array $searchCols = ['x.name'];

    protected static function db(): PDO { return Database::pdo(); }

    public static function all(?string $search = null): array
    {
        $sql = static::$listSql; $args = [];
        if ($search) {
            $parts = [];
            foreach (static::$searchCols as $c) { $parts[] = "$c LIKE ?"; $args[] = Request::like($search); }
            $sql .= ' WHERE ' . implode(' OR ', $parts);
        }
        $st = static::db()->prepare($sql . ' ORDER BY x.name');
        $st->execute($args);
        return $st->fetchAll();
    }

    public static function find(int $id): ?array
    {
        $st = static::db()->prepare(static::$listSql . ' WHERE x.id = ?');
        $st->execute([$id]);
        return $st->fetch() ?: null;
    }

    public static function create(array $d): array
    {
        $cols = static::$fillable;
        $st = static::db()->prepare('INSERT INTO ' . static::$table . ' (' . implode(',', $cols) . ') VALUES (' . implode(',', array_fill(0, count($cols), '?')) . ')');
        $st->execute(array_map(fn($c) => self::clean($d[$c] ?? null), $cols));
        return static::find((int) static::db()->lastInsertId());
    }

    public static function update(int $id, array $d): ?array
    {
        $cols = static::$fillable;
        $st = static::db()->prepare('UPDATE ' . static::$table . ' SET ' . implode(',', array_map(fn($c) => "$c = ?", $cols)) . ' WHERE id = ?');
        $st->execute([...array_map(fn($c) => self::clean($d[$c] ?? null), $cols), $id]);
        return static::find($id);
    }

    public static function delete(int $id): bool
    {
        $st = static::db()->prepare('DELETE FROM ' . static::$table . ' WHERE id = ?');
        $st->execute([$id]);
        return $st->rowCount() > 0;
    }

    private static function clean($v) { $v = is_string($v) ? trim($v) : $v; return $v === '' ? null : $v; }
}
