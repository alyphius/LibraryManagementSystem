<?php
// Usage (command line):  php tools/hash_password.php "MyNewPassword1"
// Paste the printed hash into:  UPDATE users SET password_hash='<hash>' WHERE email='admin@library.test';
if (PHP_SAPI !== 'cli') { http_response_code(403); exit; }
echo password_hash($argv[1] ?? '', PASSWORD_DEFAULT), PHP_EOL;
