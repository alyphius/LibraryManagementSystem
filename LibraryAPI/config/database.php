<?php
// Database credentials live ONLY here (server side). XAMPP defaults shown.
return [
    'host'    => getenv('LMS_DB_HOST') ?: '127.0.0.1',
    'port'    => getenv('LMS_DB_PORT') ?: '3306',
    'name'    => getenv('LMS_DB_NAME') ?: 'library_management_system',
    'user'    => getenv('LMS_DB_USER') ?: 'root',
    'pass'    => getenv('LMS_DB_PASS') !== false ? getenv('LMS_DB_PASS') : '',
    'charset' => 'utf8mb4',
];
