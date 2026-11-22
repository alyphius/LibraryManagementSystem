<?php
class Validator
{
    private array $errors = [];
    public function __construct(private array $data) {}

    private function val(string $f): string { return trim((string) ($this->data[$f] ?? '')); }
    private function fail(string $f, string $msg): self { $this->errors[$f] ??= $msg; return $this; }

    public function required(array $fields): self
    {
        foreach ($fields as $f) if ($this->val($f) === '') $this->fail($f, ucfirst(str_replace('_', ' ', $f)) . ' is required');
        return $this;
    }
    public function email(string $f, bool $required = true): self
    {
        $v = $this->val($f);
        if ($v === '') return $required ? $this->fail($f, 'Email is required') : $this;
        return filter_var($v, FILTER_VALIDATE_EMAIL) ? $this : $this->fail($f, 'Enter a valid email address');
    }
    public function password(string $f): self
    {
        $v = (string) ($this->data[$f] ?? '');
        if (strlen($v) < 8 || !preg_match('/[A-Za-z]/', $v) || !preg_match('/\d/', $v))
            $this->fail($f, 'Password must be at least 8 characters and contain letters and numbers');
        return $this;
    }
    public function max(string $f, int $len): self
    {
        if (mb_strlen($this->val($f)) > $len) $this->fail($f, "Maximum $len characters");
        return $this;
    }
    public function isbn(string $f): self
    {
        $v = strtoupper(preg_replace('/[\s-]/', '', $this->val($f)));
        $ok = false;
        if (preg_match('/^\d{13}$/', $v)) {
            $s = 0;
            for ($i = 0; $i < 13; $i++) $s += (int) $v[$i] * ($i % 2 ? 3 : 1);
            $ok = $s % 10 === 0;
        } elseif (preg_match('/^\d{9}[\dX]$/', $v)) {
            $s = 0;
            for ($i = 0; $i < 10; $i++) $s += ($v[$i] === 'X' ? 10 : (int) $v[$i]) * (10 - $i);
            $ok = $s % 11 === 0;
        }
        return $ok ? $this : $this->fail($f, 'Enter a valid ISBN-10 or ISBN-13');
    }
    public function year(string $f): self
    {
        $v = $this->val($f);
        if ($v === '') return $this;
        return (ctype_digit($v) && (int) $v >= 1000 && (int) $v <= (int) date('Y') + 1) ? $this : $this->fail($f, 'Enter a valid publication year');
    }
    public function positiveInt(string $f, bool $allowZero = false): self
    {
        $v = $this->val($f);
        return (ctype_digit($v) && ($allowZero || (int) $v > 0)) ? $this : $this->fail($f, 'Must be ' . ($allowZero ? 'zero or more' : 'a positive number'));
    }
    public function date(string $f, bool $required = true): self
    {
        $v = $this->val($f);
        if ($v === '') return $required ? $this->fail($f, ucfirst(str_replace('_', ' ', $f)) . ' is required') : $this;
        $d = DateTime::createFromFormat('Y-m-d', $v);
        return ($d && $d->format('Y-m-d') === $v) ? $this : $this->fail($f, 'Use the date format YYYY-MM-DD');
    }
    public function in(string $f, array $allowed, bool $required = true): self
    {
        $v = $this->val($f);
        if ($v === '' && !$required) return $this;
        return in_array($v, $allowed, true) ? $this : $this->fail($f, 'Invalid value for ' . str_replace('_', ' ', $f));
    }
    public function fails(): bool { return !empty($this->errors); }
    public function errors(): array { return $this->errors; }
    public function validate(): void
    {
        if ($this->fails()) Response::error('Validation failed: ' . reset($this->errors), 422, $this->errors);
    }
}
