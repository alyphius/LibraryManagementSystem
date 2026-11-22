<?php
/** Administrator-only management of administrator and librarian accounts. */
class UserController
{
    public function index($user, $p): void
    {
        $role = Request::query('role');
        Response::success(User::staff(in_array($role, ['admin', 'librarian'], true) ? $role : null), 'Staff retrieved successfully');
    }

    private function check(array $d, bool $creating): void
    {
        $v = (new Validator($d))->required(['full_name', 'email'])->email('email')->in('role', ['admin', 'librarian'])->in('status', ['active', 'disabled'], false)->max('full_name', 120);
        if ($creating || !empty($d['password'])) $v->password('password');
        $v->validate();
    }

    public function store($user, $p): void
    {
        $d = Request::body(); $this->check($d, true);
        try { $id = User::create($d['role'], trim($d['full_name']), strtolower(trim($d['email'])), $d['phone'] ?? null, $d['password'], $d['status'] ?? 'active'); }
        catch (PDOException $e) { if ($e->errorInfo[1] === 1062) Response::error('That email is already in use', 409); throw $e; }
        Response::success(User::profile($id), 'Staff account created', 201);
    }

    public function update($user, $p): void
    {
        $id = (int) $p['id'];
        $target = User::profile($id);
        if (!$target || $target['role'] === 'member') Response::error('Staff account not found', 404);
        $d = Request::body(); $this->check($d, false);
        if ($id === $user['id'] && (($d['status'] ?? 'active') !== 'active' || $d['role'] !== $target['role']))
            Response::error('You cannot disable or change the role of your own account', 409);
        $db = Database::pdo();
        try {
            User::updateBasic($id, trim($d['full_name']), strtolower(trim($d['email'])), $d['phone'] ?? null);
            $db->prepare('UPDATE users SET role_id = ?, status = ? WHERE id = ?')->execute([User::roleId($d['role']), $d['status'] ?? 'active', $id]);
            if (!empty($d['password'])) User::setPassword($id, $d['password']);
            if (($d['status'] ?? 'active') !== 'active') User::revokeAll($id);
        } catch (PDOException $e) { if ($e->errorInfo[1] === 1062) Response::error('That email is already in use', 409); throw $e; }
        Response::success(User::profile($id), 'Staff account updated');
    }

    public function destroy($user, $p): void
    {
        $id = (int) $p['id'];
        $target = User::profile($id);
        if (!$target || $target['role'] === 'member') Response::error('Staff account not found', 404);
        if ($id === $user['id']) Response::error('You cannot delete your own account', 409);
        try { User::delete($id); }
        catch (PDOException $e) { if ($e->errorInfo[1] === 1451) Response::error('This account has borrowing history. Disable it instead of deleting.', 409); throw $e; }
        Response::success(null, 'Staff account deleted');
    }
}
