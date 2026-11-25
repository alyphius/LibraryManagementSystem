<?php
/** @var Router $router */
$staff = ['admin', 'librarian'];
$admin = ['admin'];

// ---- public
$router->add('GET', '/', fn() => Response::success(['name' => 'Library Management API', 'version' => '1.0'], 'API is running'), false);

$router->add('GET', '/health', function () {
    try {
        Database::pdo()->query('SELECT 1');
        $db = 'connected';
    } catch (Throwable $e) {
        $db = 'unavailable';
    }

    Response::success(
        ['status' => 'ok', 'database' => $db, 'time' => date('c')],
        'API health check',
        $db === 'connected' ? 200 : 503
    );
}, false);

// Public department list for registration
$router->add('GET', '/departments', [MemberController::class, 'departments'], false);

$router->add('POST', '/auth/register', [AuthController::class, 'register'], false);
$router->add('POST', '/auth/login', [AuthController::class, 'login'], false);
$router->add('POST', '/auth/forgot-password', [AuthController::class, 'forgotPassword'], false);
$router->add('POST', '/auth/reset-password', [AuthController::class, 'resetPassword'], false);
$router->add('POST', '/auth/register', [AuthController::class, 'register'], false);
$router->add('POST', '/auth/login', [AuthController::class, 'login'], false);
$router->add('POST', '/auth/forgot-password', [AuthController::class, 'forgotPassword'], false);
$router->add('POST', '/auth/reset-password', [AuthController::class, 'resetPassword'], false);

// ---- online payment pages (opened in the phone browser, so no token)
$router->add('GET', '/payments/return', [PaymentController::class, 'returnPage'], false);
$router->add('GET', '/payments/sandbox/{ref}', [PaymentController::class, 'sandboxPage'], false);
$router->add('POST', '/payments/sandbox/{ref}', [PaymentController::class, 'sandboxConfirm'], false);

// ---- any authenticated user
$router->add('POST', '/auth/logout', [AuthController::class, 'logout']);
$router->add('GET', '/auth/me', [AuthController::class, 'me']);
$router->add('POST', '/auth/profile/photo', [AuthController::class, 'uploadProfilePhoto']);
$router->add('PUT', '/auth/profile', [AuthController::class, 'updateProfile']);
$router->add('POST', '/auth/change-password', [AuthController::class, 'changePassword']);
$router->add('GET', '/dashboard', [DashboardController::class, 'index']);


$router->add('GET', '/categories', [CategoryController::class, 'index']);
$router->add('GET', '/categories/{id}', [CategoryController::class, 'show']);
$router->add('GET', '/authors', [AuthorController::class, 'index']);
$router->add('GET', '/authors/{id}', [AuthorController::class, 'show']);
$router->add('GET', '/publishers', [PublisherController::class, 'index']);
$router->add('GET', '/publishers/{id}', [PublisherController::class, 'show']);
$router->add('GET', '/books', [BookController::class, 'index']);
$router->add('GET', '/books/{id}', [BookController::class, 'show']);
$router->add('GET', '/books/{id}/download', [BookController::class, 'download']);

// member scope is enforced inside the controllers (members only see their own records)
$router->add('GET', '/borrowings', [BorrowingController::class, 'index']);
$router->add('GET', '/borrowings/{id}', [BorrowingController::class, 'show']);
$router->add('GET', '/fines', [FineController::class, 'index']);

$router->add('POST', '/payments/initiate', [PaymentController::class, 'initiate'], true, ['member']);
$router->add('GET', '/payments/{ref}/verify', [PaymentController::class, 'verify']);

// ---- librarian + administrator
foreach (['categories' => CategoryController::class, 'authors' => AuthorController::class, 'publishers' => PublisherController::class] as $resource => $ctl) {
    $router->add('POST', "/$resource", [$ctl, 'store'], true, $staff);
    $router->add('PUT', "/$resource/{id}", [$ctl, 'update'], true, $staff);
    $router->add('DELETE', "/$resource/{id}", [$ctl, 'destroy'], true, $staff);
}
$router->add('POST', '/books', [BookController::class, 'store'], true, $staff);
$router->add('PUT', '/books/{id}', [BookController::class, 'update'], true, $staff);
$router->add('DELETE', '/books/{id}', [BookController::class, 'destroy'], true, $staff);
$router->add('POST', '/books/{id}/cover', [BookController::class, 'uploadCover'], true, $staff);
$router->add('POST', '/books/{id}/file', [BookController::class, 'uploadFile'], true, $staff);

$router->add('GET', '/members', [MemberController::class, 'index'], true, $staff);
$router->add('GET', '/members/{id}', [MemberController::class, 'show'], true, $staff);
$router->add('POST', '/members', [MemberController::class, 'store'], true, $staff);
$router->add('PUT', '/members/{id}', [MemberController::class, 'update'], true, $staff);
$router->add('DELETE', '/members/{id}', [MemberController::class, 'destroy'], true, $staff);
$router->add(
    'POST',
    '/departments',
    [MemberController::class, 'storeDepartment'],
    true,
    ['admin', 'librarian', 'member']
);

$router->add('POST', '/borrowings', [BorrowingController::class, 'store'], true, $staff);
$router->add('POST', '/returns', [ReturnController::class, 'store'], true, $staff);
$router->add('POST', '/fines/{id}/pay', [FineController::class, 'pay'], true, $staff);
$router->add('GET', '/settings', [FineController::class, 'settings'], true, $staff);
$router->add('GET', '/reports/summary', [ReportController::class, 'summary'], true, $staff);

// ---- administrator only
$router->add('PUT', '/settings', [FineController::class, 'updateSettings'], true, $admin);
$router->add('GET', '/users', [UserController::class, 'index'], true, $admin);
$router->add('POST', '/users', [UserController::class, 'store'], true, $admin);
$router->add('PUT', '/users/{id}', [UserController::class, 'update'], true, $admin);
$router->add('DELETE', '/users/{id}', [UserController::class, 'destroy'], true, $admin);