<?php
class AuthMiddleware
{
    /** Validates the bearer token; returns the authenticated user or ends the request with 401/403. */
    public static function handle(): array
    {
        $token = Request::bearerToken();
        if (!$token) Response::error('Authentication required', 401);

        $st = Database::pdo()->prepare(
            "SELECT u.id, u.full_name, u.email, u.phone, u.status, r.name AS role, t.id AS token_id,
                    (SELECT m.id FROM members m WHERE m.user_id = u.id LIMIT 1) AS member_id
             FROM api_tokens t
             JOIN users u ON u.id = t.user_id
             JOIN roles r ON r.id = u.role_id
             WHERE t.token_hash = ? AND t.revoked_at IS NULL AND t.expires_at > ?"
        );
        $st->execute([hash('sha256', $token), date('Y-m-d H:i:s')]);
        $user = $st->fetch();
        if (!$user) Response::error('Invalid or expired token. Please log in again.', 401);
        if ($user['status'] !== 'active') Response::error('Your account is disabled', 403);
        $user['id'] = (int) $user['id'];
        $user['member_id'] = $user['member_id'] !== null ? (int) $user['member_id'] : null;
        return $user;
    }
}
