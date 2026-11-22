<?php
class BorrowingController
{
    public function index($user, $p): void
    {
        Fine::syncOverdue();
        [$page, $per, $off] = Request::page();
        $f = ['status' => Request::query('status'), 'search' => Request::query('search'), 'book_id' => Request::query('book_id'),
              'from' => Request::query('from'), 'to' => Request::query('to'), 'member_id' => Request::query('member_id')];
        if (!RoleMiddleware::isStaff($user)) $f['member_id'] = $user['member_id'] ?: -1;   // members only ever see their own records
        [$items, $total] = Borrowing::list($f, $per, $off);
        Response::paginated($items, $page, $per, $total, $total ? 'Borrowings retrieved successfully' : 'No borrowing records found');
    }

    public function show($user, $p): void
    {
        Fine::syncOverdue();
        $b = Borrowing::find((int) $p['id']);
        if (!$b || (!RoleMiddleware::isStaff($user) && $b['member_id'] !== $user['member_id'])) Response::error('Borrowing record not found', 404);
        Response::success($b, 'Borrowing retrieved successfully');
    }

    public function store($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['book_id', 'member_id', 'due_date'])->positiveInt('book_id')->positiveInt('member_id')->date('due_date')->max('notes', 255)->validate();
        $today = date('Y-m-d');
        if ($d['due_date'] <= $today) Response::error('The expected return date must be after today', 422, ['due_date' => 'Must be after today']);
        if ($d['due_date'] > date('Y-m-d', strtotime('+180 days'))) Response::error('The expected return date is too far in the future (max 180 days)', 422, ['due_date' => 'Too far']);
        $r = Borrowing::issue((int) $d['book_id'], (int) $d['member_id'], $d['due_date'], $user['id'], $d['notes'] ?? null);
        if (is_array($r)) Response::error($r[0], $r[1]);
        Response::success(Borrowing::find($r), 'Book issued successfully', 201);
    }
}
