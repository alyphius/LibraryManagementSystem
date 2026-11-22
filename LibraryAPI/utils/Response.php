<?php
class Response
{
    public static function json(array $payload, int $code = 200): void
    {
        http_response_code($code);
        header('Content-Type: application/json; charset=utf-8');
        echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_PARTIAL_OUTPUT_ON_ERROR);
        exit;
    }

    public static function success($data = null, string $message = 'OK', int $code = 200): void
    {
        self::json(['success' => true, 'message' => $message, 'data' => $data], $code);
    }

    public static function error(string $message, int $code = 400, $errors = null): void
    {
        $p = ['success' => false, 'message' => $message, 'data' => null];
        if ($errors !== null) $p['errors'] = $errors;
        self::json($p, $code);
    }

    public static function paginated(array $items, int $page, int $perPage, int $total, string $message = 'OK'): void
    {
        self::success([
            'items' => $items, 'page' => $page, 'per_page' => $perPage,
            'total' => $total, 'total_pages' => (int) max(1, ceil($total / max(1, $perPage))),
        ], $message);
    }
}
