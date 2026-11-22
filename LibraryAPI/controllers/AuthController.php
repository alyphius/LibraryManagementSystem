
<?php
class AuthController
{
    public function register($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['full_name', 'email', 'password'])->email('email')->password('password')->max('full_name', 120)->validate();
        $db = Database::pdo();
        $db->beginTransaction();
        try {
            $uid = User::create('member', trim($d['full_name']), strtolower(trim($d['email'])), $d['phone'] ?? null, $d['password']);
            Member::create([
                'member_code' => trim($d['member_code'] ?? '') ?: Member::nextCode(), 'full_name' => $d['full_name'], 'email' => strtolower(trim($d['email'])),
                'department_id' => $d['department_id'] ?? null, 'phone' => $d['phone'] ?? null, 'address' => $d['address'] ?? null, 'status' => 'active',
            ], $uid);
            $db->commit();
        } catch (PDOException $e) {
            $db->rollBack();
            if ($e->errorInfo[1] === 1062) Response::error('That email or student/staff ID is already registered', 409);
            throw $e;
        }
        Response::success(User::profile($uid), 'Registration successful. You can now log in.', 201);
    }

    public function login($user, $p): void
    {
        $d = Request::body();

        (new Validator($d))
            ->required(['email', 'password'])
            ->validate();

        $row = User::findAuthByEmail(strtolower(trim($d['email'])));

        if (!$row || !password_verify($d['password'], $row['password_hash'])) {
            Response::error('Invalid email or password', 401);
        }

        if ($row['status'] !== 'active') {
            Response::error('Your account is disabled. Contact the library.', 403);
        }

        if (password_needs_rehash($row['password_hash'], PASSWORD_DEFAULT)) {
            Database::pdo()
                ->prepare('UPDATE users SET password_hash = ? WHERE id = ?')
                ->execute([
                    password_hash($d['password'], PASSWORD_DEFAULT),
                    $row['id']
                ]);
        }

        // Automatically create or refresh overdue fines on login.
        Fine::syncOverdue();

        [$token, $expires] = User::issueToken(
            (int) $row['id'],
            !empty($d['remember'])
        );

        Response::success([
            'token' => $token,
            'expires_at' => $expires,
            'user' => User::profile((int) $row['id'])
        ], 'Login successful');
    }

    public function logout($user, $p): void
    {
        User::revokeToken((int) $user['token_id']);
        Response::success(null, 'Logged out');
    }

    public function me($user, $p): void
    {
        Response::success(User::profile($user['id']), 'Profile retrieved');
    }

    /**
     * Upload or replace the logged-in user's profile photo.
     * Available to members, librarians, and administrators.
     */
    public function uploadProfilePhoto($user, $p): void
    {
        $f = $_FILES['file'] ?? null;

        if (!$f || ($f['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK) {
            Response::error('No profile photo received or upload failed', 400);
        }

        if (!is_uploaded_file($f['tmp_name'])) {
            Response::error('Invalid uploaded file', 400);
        }

        $max = Database::config('max_upload_mb') * 1024 * 1024;

        if ($f['size'] <= 0 || $f['size'] > $max) {
            Response::error(
                'Photo is too large or empty (max ' . Database::config('max_upload_mb') . ' MB)',
                413
            );
        }

        $image = @getimagesize($f['tmp_name']);

        if ($image === false) {
            Response::error('Please upload a valid image', 415);
        }

        $mimeExtensions = [
            'image/jpeg' => 'jpg',
            'image/png'  => 'png',
            'image/webp' => 'webp',
        ];

        $mime = $image['mime'] ?? '';

        if (!isset($mimeExtensions[$mime])) {
            Response::error('Only JPG, PNG, and WEBP images are allowed', 415);
        }

        $ext = $mimeExtensions[$mime];

        $uploadDir = Database::config('upload_dir');
        $profileDir = $uploadDir . '/profiles';

        if (!is_dir($profileDir) && !mkdir($profileDir, 0755, true)) {
            Response::error('Could not create profile photo directory', 500);
        }

        $name = bin2hex(random_bytes(12)) . '.' . $ext;
        $dest = $profileDir . '/' . $name;

        if (!move_uploaded_file($f['tmp_name'], $dest)) {
            Response::error('Could not save profile photo', 500);
        }

        $relativePath = 'profiles/' . $name;

        $db = Database::pdo();
        $st = $db->prepare(
            'UPDATE users SET profile_photo = ? WHERE id = ?'
        );

        $st->execute([
            $relativePath,
            (int) $user['id']
        ]);

        Response::success(
            User::profile((int) $user['id']),
            'Profile photo uploaded successfully'
        );
    }

    public function updateProfile($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['full_name'])->max('full_name', 120)->validate();
        $cur = User::profile($user['id']);
        $db = Database::pdo();
        $db->beginTransaction();
        try {
            User::updateBasic($user['id'], trim($d['full_name']), $cur['email'], $d['phone'] ?? null);
            if ($user['member_id']) {
                $db->prepare('UPDATE members SET full_name = ?, phone = ?, address = ?, department_id = ? WHERE id = ?')
                   ->execute([trim($d['full_name']), ($d['phone'] ?? '') ?: null, ($d['address'] ?? '') ?: null, ($d['department_id'] ?? null) ?: null, $user['member_id']]);
            }
            $db->commit();
        } catch (Throwable $e) {
            $db->rollBack();
            throw $e;
        }
        Response::success(User::profile($user['id']), 'Profile updated');
    }

    public function changePassword($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['current_password', 'new_password'])->password('new_password')->validate();
        if (!password_verify($d['current_password'], User::passwordHash($user['id']))) Response::error('Current password is incorrect', 422, ['current_password' => 'Current password is incorrect']);
        User::setPassword($user['id'], $d['new_password']);
        Response::success(null, 'Password changed. Please log in again.');
    }

    public function forgotPassword($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->email('email')->validate();
        $row = User::findAuthByEmail(strtolower(trim($d['email'])));
        $out = null;
        if ($row) {
            $code = (string) random_int(100000, 999999);
            Database::pdo()->prepare('INSERT INTO password_resets (user_id, code_hash, expires_at) VALUES (?,?,?)')
                ->execute([$row['id'], hash('sha256', $code), date('Y-m-d H:i:s', strtotime('+' . Database::config('reset_ttl_minutes') . ' minutes'))]);
            // No mail server on XAMPP: in debug mode the code is returned (and logged) so the flow can be demonstrated.
            error_log("[LMS] Password reset code for {$d['email']}: $code");
            if (Database::config('debug')) $out = ['dev_reset_code' => $code];
        }
        Response::success($out, 'If that email is registered, a reset code has been generated.');
    }

    public function resetPassword($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['email', 'code', 'new_password'])->email('email')->password('new_password')->validate();
        $row = User::findAuthByEmail(strtolower(trim($d['email'])));
        $ok = false;
        if ($row) {
            $st = Database::pdo()->prepare('SELECT id FROM password_resets WHERE user_id = ? AND code_hash = ? AND used_at IS NULL AND expires_at > ? ORDER BY id DESC LIMIT 1');
            $st->execute([$row['id'], hash('sha256', trim($d['code'])), date('Y-m-d H:i:s')]);
            $rid = $st->fetchColumn();
            if ($rid) {
                Database::pdo()->prepare('UPDATE password_resets SET used_at = ? WHERE id = ?')->execute([date('Y-m-d H:i:s'), $rid]);
                User::setPassword((int) $row['id'], $d['new_password']);
                $ok = true;
            }
        }
        $ok ? Response::success(null, 'Password reset successful. You can now log in.') : Response::error('Invalid or expired reset code', 400);
    }
}
