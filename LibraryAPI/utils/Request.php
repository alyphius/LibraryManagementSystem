<?php
class Request
{
    private static ?array $body = null;

    public static function body(): array
    {
        if (self::$body === null) {
            $d = json_decode(file_get_contents('php://input') ?: '', true);
            self::$body = is_array($d) ? $d : $_POST;
        }
        return self::$body;
    }

    public static function query(string $key, $default = null)
    {
        return isset($_GET[$key]) && $_GET[$key] !== '' ? $_GET[$key] : $default;
    }

    /** @return array [page, perPage, offset] */
    public static function page(): array
    {
        $p  = max(1, (int) self::query('page', 1));
        $pp = min(100, max(1, (int) self::query('per_page', 20)));
        return [$p, $pp, ($p - 1) * $pp];
    }

    public static function bearerToken(): ?string
    {
        $h = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
        if ($h === '' && function_exists('apache_request_headers')) {
            foreach (apache_request_headers() as $k => $v) {
                if (strtolower($k) === 'authorization') { $h = $v; break; }
            }
        }
        return preg_match('/^Bearer\s+(\S+)$/i', $h, $m) ? $m[1] : null;
    }

    public static function like(string $s): string
    {
        return '%' . addcslashes($s, '%_\\') . '%';
    }
}
