<?php
class FineController
{
    public function index($user, $p): void
    {
        Fine::syncOverdue();
        [$page, $per, $off] = Request::page();
        $f = ['status' => Request::query('status'), 'search' => Request::query('search'), 'from' => Request::query('from'), 'to' => Request::query('to'), 'member_id' => Request::query('member_id')];
        if (!RoleMiddleware::isStaff($user)) $f['member_id'] = $user['member_id'] ?: -1;
        [$items, $total, $totals] = Fine::list($f, $per, $off);
        Response::success(['items' => $items, 'page' => $page, 'per_page' => $per, 'total' => $total, 'total_pages' => (int) max(1, ceil($total / $per)),
                           'outstanding' => $totals['outstanding'], 'collected' => $totals['collected']], 'Fines retrieved successfully');
    }

    public function pay($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['amount'])->in('method', ['cash', 'card', 'mobile'], false)->validate();
        if (!is_numeric($d['amount'])) Response::error('Amount must be a number', 422);
        $r = Fine::pay((int) $p['id'], round((float) $d['amount'], 2), $d['method'] ?? 'cash', $d['note'] ?? null, $user['id']);
        is_string($r) ? Response::error($r, 422) : Response::success($r, 'Payment recorded successfully');
    }

    public function settings($user, $p): void { Response::success(Setting::all(), 'Settings retrieved successfully'); }

    public function updateSettings($user, $p): void
    {
        $d = Request::body(); $errors = [];
        foreach (Setting::keys() as $k) {
            if (!isset($d[$k])) continue;
            $ok = is_numeric($d[$k]) && (float) $d[$k] >= 0 && ($k === 'daily_fine_rate' || $k === 'fine_block_limit' || ((int) $d[$k] >= 1 && (int) $d[$k] == $d[$k]));
            if (!$ok) $errors[$k] = 'Invalid value';
        }
        if ($errors) Response::error('Validation failed', 422, $errors);
        foreach (Setting::keys() as $k) if (isset($d[$k])) Setting::set($k, (string) $d[$k]);
        Response::success(Setting::all(), 'Settings saved');
    }
}
