<?php
class MemberController
{
    public function index($user, $p): void
    {
        [$page, $per, $off] = Request::page();
        [$items, $total] = Member::list(Request::query('search'), Request::query('status'), Request::query('department_id') ? (int) Request::query('department_id') : null, $per, $off);
        Response::paginated($items, $page, $per, $total, $total ? 'Members retrieved successfully' : 'No members found');
    }

    public function show($user, $p): void
    {
        $m = Member::find((int) $p['id']);
        $m ? Response::success($m, 'Member retrieved successfully') : Response::error('Member not found', 404);
    }

    private function check(array $d, bool $creating): void
    {
        $v = (new Validator($d))->required(['member_code', 'full_name', 'email'])->email('email')->in('status', ['active', 'suspended', 'expired'], false)->max('full_name', 120)->max('member_code', 40);
        if ($creating) $v->required(['password'])->password('password');
        $v->validate();
    }

    public function store($user, $p): void
    {
        $d = Request::body(); $this->check($d, true);
        $db = Database::pdo(); $db->beginTransaction();
        try {
            $uid = User::create('member', trim($d['full_name']), strtolower(trim($d['email'])), $d['phone'] ?? null, $d['password']);
            $d['email'] = strtolower(trim($d['email']));
            $id = Member::create($d, $uid);
            $db->commit();
        } catch (PDOException $e) {
            $db->rollBack();
            if ($e->errorInfo[1] === 1062) Response::error('Email or student/staff ID already exists', 409);
            if ($e->errorInfo[1] === 1452) Response::error('Selected department does not exist', 422);
            throw $e;
        }
        Response::success(Member::find($id), 'Member registered successfully', 201);
    }

    public function update($user, $p): void
    {
        $id = (int) $p['id'];
        $m = Member::find($id);
        if (!$m) Response::error('Member not found', 404);
        $d = Request::body(); $this->check($d, false);
        $d['email'] = strtolower(trim($d['email']));
        $db = Database::pdo(); $db->beginTransaction();
        try {
            Member::update($id, $d);
            if ($m['user_id']) {
                User::updateBasic((int) $m['user_id'], trim($d['full_name']), $d['email'], $d['phone'] ?? null);
                $db->prepare('UPDATE users SET status = ? WHERE id = ?')->execute([($d['status'] ?? 'active') === 'active' ? 'active' : 'disabled', $m['user_id']]);
                if (!empty($d['password'])) { (new Validator($d))->password('password')->validate(); User::setPassword((int) $m['user_id'], $d['password']); }
            }
            $db->commit();
        } catch (PDOException $e) {
            $db->rollBack();
            if ($e->errorInfo[1] === 1062) Response::error('Email or student/staff ID already exists', 409);
            throw $e;
        }
        Response::success(Member::find($id), 'Member updated successfully');
    }

    public function destroy($user, $p): void
    {
        $id = (int) $p['id'];
        $m = Member::find($id);
        if (!$m) Response::error('Member not found', 404);
        if ($m['active_borrowings'] > 0) Response::error('Member still has borrowed books', 409);
        $db = Database::pdo(); $db->beginTransaction();
        try {
            Member::delete($id);
            if ($m['user_id']) User::delete((int) $m['user_id']);
            $db->commit();
        } catch (PDOException $e) {
            $db->rollBack();
            if ($e->errorInfo[1] === 1451) Response::error('This member has borrowing history. Set the membership to expired instead of deleting.', 409);
            throw $e;
        }
        Response::success(null, 'Member deleted successfully');
    }

    public function departments($user, $p): void { Response::success(Member::departments(), 'Departments retrieved successfully'); }

    public function storeDepartment($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['name'])->max('name', 120)->validate();
        try { Database::pdo()->prepare('INSERT INTO departments (name) VALUES (?)')->execute([trim($d['name'])]); }
        catch (PDOException $e) { if ($e->errorInfo[1] === 1062) Response::error('Department already exists', 409); throw $e; }
        Response::success(Member::departments(), 'Department added', 201);
    }
}
