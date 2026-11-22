<?php
/** Online payment of fines by the member (Chapa checkout, or a built-in sandbox for demos). */
class PaymentController
{
    private function cfg(): array { return Database::config('payment'); }

    private function baseUrl(): string
    {
        $https = !empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off';
        return ($https ? 'https' : 'http') . '://' . $_SERVER['HTTP_HOST'] . rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'])), '/');
    }

    private function find(string $ref): ?array
    {
        $st = Database::pdo()->prepare('SELECT * FROM payment_requests WHERE tx_ref = ?');
        $st->execute([$ref]);
        return $st->fetch() ?: null;
    }

    private function chapa(string $method, string $path, ?array $body = null): ?array
    {
        $ch = curl_init('https://api.chapa.co/v1' . $path);
        $opts = [CURLOPT_RETURNTRANSFER => true, CURLOPT_TIMEOUT => 25,
                 CURLOPT_HTTPHEADER => ['Authorization: Bearer ' . $this->cfg()['chapa_secret'], 'Content-Type: application/json']];
        if ($method === 'POST') { $opts[CURLOPT_POST] = true; $opts[CURLOPT_POSTFIELDS] = json_encode($body); }
        curl_setopt_array($ch, $opts);
        $out = curl_exec($ch);
        if ($out === false) error_log('[LMS] Chapa request failed: ' . curl_error($ch));
        curl_close($ch);
        $j = $out === false ? null : json_decode($out, true);
        return is_array($j) ? $j : null;
    }

    /** POST /payments/initiate  {fine_id, amount?}  (members, own fines only) */
    public function initiate($user, $p): void
    {
        $d = Request::body();
        (new Validator($d))->required(['fine_id'])->positiveInt('fine_id')->validate();
        $fine = Fine::find((int) $d['fine_id']);
        if (!$fine || $fine['member_id'] !== $user['member_id']) Response::error('Fine not found', 404);
        $balance = round($fine['balance'], 2);
        if ($balance <= 0) Response::error('This fine is already paid', 409);
        $amount = (isset($d['amount']) && $d['amount'] !== '') ? round((float) $d['amount'], 2) : $balance;
        if ($amount <= 0 || $amount > $balance + 0.001) Response::error('The amount must be between 0.01 and ' . number_format($balance, 2), 422);

        $cfg = $this->cfg();
        $mode = $cfg['mode'] === 'chapa' ? 'chapa' : 'sandbox';
        if ($mode === 'chapa' && $cfg['chapa_secret'] === '') Response::error('Online payment is not configured on the server (missing Chapa key)', 503);

        $ref = 'LMS-' . $fine['id'] . '-' . bin2hex(random_bytes(6));
        $base = $this->baseUrl();
        if ($mode === 'chapa') {
            $parts = explode(' ', trim($user['full_name']), 2);
            $res = $this->chapa('POST', '/transaction/initialize', [
                'amount' => number_format($amount, 2, '.', ''), 'currency' => $cfg['currency'], 'email' => $user['email'],
                'first_name' => $parts[0], 'last_name' => $parts[1] ?? $parts[0], 'tx_ref' => $ref,
                'return_url' => "$base/payments/return?tx_ref=$ref",
                'customization' => ['title' => 'Library fine', 'description' => 'Library fine payment'],
            ]);
            $url = $res['data']['checkout_url'] ?? null;
            if (!$url) Response::error('The payment provider is not available right now. ' . ($res['message'] ?? ''), 502);
        } else {
            $url = "$base/payments/sandbox/$ref";
        }
        Database::pdo()->prepare('INSERT INTO payment_requests (fine_id, member_id, tx_ref, amount, currency, provider, checkout_url) VALUES (?,?,?,?,?,?,?)')
            ->execute([$fine['id'], $user['member_id'], $ref, $amount, $cfg['currency'], $mode, $url]);
        Response::success(['tx_ref' => $ref, 'checkout_url' => $url, 'mode' => $mode, 'amount' => $amount], 'Payment started', 201);
    }

    /** GET /payments/{ref}/verify  - the app calls this when the user comes back from the browser */
    public function verify($user, $p): void
    {
        $req = $this->find((string) $p['ref']);
        if (!$req || (!RoleMiddleware::isStaff($user) && (int) $req['member_id'] !== $user['member_id'])) Response::error('Payment not found', 404);
        $status = $this->settle($req);
        Response::success(['status' => $status, 'fine' => Fine::find((int) $req['fine_id'])], 'Payment status');
    }

    /** Asks the provider (Chapa) whether it was paid; applies the payment exactly once. */
    private function settle(array $req): string
    {
        if ($req['status'] !== 'pending') return $req['status'];
        if ($req['provider'] === 'chapa') {
            $r = $this->chapa('GET', '/transaction/verify/' . rawurlencode($req['tx_ref']));
            $paid = (($r['data']['status'] ?? '') === 'success') && abs((float) ($r['data']['amount'] ?? $req['amount']) - (float) $req['amount']) < 0.01;
            return $paid ? $this->apply($req) : 'pending';
        }
        return 'pending';   // sandbox waits for the sandbox page button
    }

    private function apply(array $req): string
    {
        $db = Database::pdo();
        $st = $db->prepare("UPDATE payment_requests SET status = 'success', completed_at = ? WHERE id = ? AND status = 'pending'");
        $st->execute([date('Y-m-d H:i:s'), $req['id']]);
        if ($st->rowCount() === 0) return 'success';            // already processed (double click / app + browser)
        $fine = Fine::find((int) $req['fine_id']);
        $amount = min((float) $req['amount'], $fine ? $fine['balance'] : 0);
        if ($amount > 0) {
            $uid = $db->prepare('SELECT user_id FROM members WHERE id = ?');
            $uid->execute([$req['member_id']]);
            $r = Fine::pay((int) $req['fine_id'], $amount, $req['provider'], 'Online payment ' . $req['tx_ref'], (int) $uid->fetchColumn());
            if (is_string($r)) error_log('[LMS] Online payment could not be applied: ' . $r);
        }
        return 'success';
    }

    // ------------------------------------------------------------ browser pages
    public function returnPage($user, $p): void
    {
        $req = $this->find((string) Request::query('tx_ref', ''));
        if (!$req) $this->page('Payment not found', 'We could not find this payment.', 404);
        $s = $this->settle($req);
        if ($s === 'success') $this->page('Payment received', 'Thank you! Your fine payment was recorded. You can close this page and return to the Library app.');
        $this->page('Payment pending', 'We have not received the payment yet. If you already paid, wait a moment, then return to the Library app and it will update.');
    }

    public function sandboxPage($user, $p): void
    {
        $req = $this->sandboxRequest((string) $p['ref']);
        $amt = number_format((float) $req['amount'], 2) . ' ' . htmlspecialchars($req['currency']);
        $form = '<p><b>pay</b> – no real money is used.</p><p>Fine payment: <b>' . $amt . '</b></p>'
              . '<form method="post"><button type="submit">Pay</button></form>';
        $this->page('Library fine payment', $form, 200, true);
    }

    public function sandboxConfirm($user, $p): void
    {
        $req = $this->sandboxRequest((string) $p['ref']);
        $this->apply($req);
        $this->page('Payment received', 'Payment recorded. Close this page and return to the Library app.');
    }

    private function sandboxRequest(string $ref): array
    {
        $req = $this->find($ref);
        if ($this->cfg()['mode'] !== 'sandbox' || !$req || $req['provider'] !== 'sandbox') $this->page('Not available', 'This payment page is not available.', 404);
        return $req;
    }

    private function page(string $title, string $body, int $code = 200, bool $raw = false): void
    {
        http_response_code($code);
        header('Content-Type: text/html; charset=utf-8');
        $t = htmlspecialchars($title);
        $b = $raw ? $body : '<p>' . htmlspecialchars($body) . '</p>';
        echo "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>$t</title>"
           . "<style>body{font-family:sans-serif;background:#F5F3FC;color:#20243A;display:flex;justify-content:center;padding:24px}"
           . ".c{background:#fff;border-radius:20px;padding:24px;max-width:420px;box-shadow:0 4px 16px #0002}"
           . "h2{color:#6C4CE3}button{background:linear-gradient(90deg,#6C4CE3,#3985F7,#ED5AA7);color:#fff;border:0;border-radius:14px;padding:14px 18px;font-size:16px;width:100%}</style>"
           . "</head><body><div class='c'><h2>$t</h2>$b</div></body></html>";
        exit;
    }
}