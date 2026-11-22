<?php
class RoleMiddleware
{
    public static function require(array $user, array $roles): void
    {
        if (!in_array($user['role'], $roles, true)) Response::error('You do not have permission to perform this action', 403);
    }
    public static function isStaff(array $user): bool { return in_array($user['role'], ['admin', 'librarian'], true); }
}
