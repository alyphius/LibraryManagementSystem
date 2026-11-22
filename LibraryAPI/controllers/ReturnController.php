<?php
class ReturnController
{
    public function store($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['borrowing_id'])->positiveInt('borrowing_id')->validate();
        $r = Borrowing::giveBack((int) $d['borrowing_id'], $user['id']);
        if (isset($r[1]) && is_int($r[1])) Response::error($r[0], $r[1]);
        [$borrowing, $fine] = $r;
        $msg = $fine ? 'Book returned late. Fine of ' . number_format($fine['amount'], 2) . ' recorded.' : 'Book returned successfully';
        Response::success(['borrowing' => $borrowing, 'fine' => $fine], $msg);
    }
}
