<?php
declare(strict_types=1);

$app = require __DIR__ . '/config/app.php';
date_default_timezone_set($app['timezone']);
error_reporting(E_ALL);
ini_set('display_errors', '0');

// CORS (only needed when testing from a browser / Postman)
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Headers: Authorization, Content-Type');
header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
header('X-Content-Type-Options: nosniff');
if (($_SERVER['REQUEST_METHOD'] ?? '') === 'OPTIONS') { http_response_code(204); exit; }

spl_autoload_register(function (string $class) {
    foreach (['utils', 'middleware', 'models', 'controllers'] as $dir) {
        $f = __DIR__ . "/$dir/$class.php";
        if (is_file($f)) { require $f; return; }
    }
});

set_exception_handler(function (Throwable $e) use ($app) {
    error_log('[LMS] ' . $e);
    $msg = $e instanceof PDOException ? 'A database error occurred' : 'Internal server error';
    Response::error($app['debug'] ? $msg . ': ' . $e->getMessage() : $msg, 500);
});

// Path relative to this folder, e.g. /books/5
$base = rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'])), '/');
$path = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH) ?: '/';
if ($base !== '' && str_starts_with($path, $base)) $path = substr($path, strlen($base));
$path = '/' . trim(preg_replace('#^/index\.php#', '', $path), '/');

$router = new Router();
require __DIR__ . '/routes/api.php';
$router->dispatch($_SERVER['REQUEST_METHOD'], $path);