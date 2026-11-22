<?php
class BookController
{
    public function index($user, $p): void
    {
        [$page, $per, $off] = Request::page();
        [$items, $total] = Book::list([
            'search' => Request::query('search'), 'category_id' => Request::query('category_id'), 'author_id' => Request::query('author_id'),
            'publisher_id' => Request::query('publisher_id'), 'available' => Request::query('available'),
        ], $per, $off);
        Response::paginated($items, $page, $per, $total, $total ? 'Books retrieved successfully' : 'No books found');
    }

    public function show($user, $p): void
    {
        $b = Book::find((int) $p['id']);
        $b ? Response::success($b, 'Book retrieved successfully') : Response::error('Book not found', 404);
    }

    private function validate(array $d): void
    {
        (new Validator($d))->required(['title', 'isbn', 'category_id', 'total_copies'])->max('title', 255)->isbn('isbn')->year('publication_year')
            ->positiveInt('category_id')->positiveInt('total_copies')->max('edition', 40)->validate();
    }

    public function store($user, $p): void
    {
        $d = Request::body(); $this->validate($d);
        try { $id = Book::create($d); }
        catch (PDOException $e) { $this->dbError($e); }
        Response::success(Book::find($id), 'Book added successfully', 201);
    }

    public function update($user, $p): void
    {
        $id = (int) $p['id'];
        $raw = Book::raw($id);
        if (!$raw) Response::error('Book not found', 404);
        $d = Request::body(); $this->validate($d);
        if ((int) $d['total_copies'] < (int) $raw['borrowed_copies'])
            Response::error('Total copies cannot be less than the ' . $raw['borrowed_copies'] . ' copies currently borrowed', 422, ['total_copies' => 'Too low']);
        try { Book::update($id, $d, (int) $raw['borrowed_copies']); }
        catch (PDOException $e) { $this->dbError($e); }
        Response::success(Book::find($id), 'Book updated successfully');
    }

    public function destroy($user, $p): void
    {
        $id = (int) $p['id'];
        $raw = Book::raw($id);
        if (!$raw) Response::error('Book not found', 404);
        if ((int) $raw['borrowed_copies'] > 0) Response::error('This book has copies currently borrowed and cannot be deleted', 409);
        try { Book::delete($id); }
        catch (PDOException $e) { $this->dbError($e); }
        foreach ([$raw['cover_image'], $raw['file_path']] as $rel) {
            if ($rel && ($f = $this->safePath($rel)) && is_file($f)) @unlink($f);
        }
        Response::success(null, 'Book deleted successfully');
    }

    public function uploadCover($user, $p): void { $this->upload((int) $p['id'], 'cover'); }
    public function uploadFile($user, $p): void { $this->upload((int) $p['id'], 'file'); }

    private function upload(int $id, string $kind): void
    {
        $raw = Book::raw($id);
        if (!$raw) Response::error('Book not found', 404);
        $f = $_FILES['file'] ?? null;
        if (!$f || $f['error'] !== UPLOAD_ERR_OK) {
            $why = ($f['error'] ?? 0) === UPLOAD_ERR_INI_SIZE ? 'File is larger than the server limit (raise upload_max_filesize in php.ini)' : 'No file received';
            Response::error($why, 400);
        }
        $max = Database::config('max_upload_mb') * 1024 * 1024;
        if ($f['size'] > $max) Response::error('File is too large (max ' . Database::config('max_upload_mb') . ' MB)', 413);
        $orig = basename(str_replace('\\', '/', (string) $f['name']));
        $ext = strtolower(pathinfo($orig, PATHINFO_EXTENSION));
        $allowed = Database::config($kind === 'cover' ? 'allowed_cover_ext' : 'allowed_file_ext');
        if (!in_array($ext, $allowed, true)) Response::error("File type .$ext is not allowed", 415);
        if ($kind === 'cover' && @getimagesize($f['tmp_name']) === false) Response::error('The cover must be a valid image', 415);

        $dir = $kind === 'cover' ? 'covers' : 'books';
        $name = bin2hex(random_bytes(12)) . '.' . $ext;
        $dest = Database::config('upload_dir') . "/$dir/$name";
        if (!move_uploaded_file($f['tmp_name'], $dest)) Response::error('Could not store the uploaded file', 500);

        $old = $kind === 'cover' ? $raw['cover_image'] : $raw['file_path'];
        if ($old && ($of = $this->safePath($old)) && is_file($of)) @unlink($of);
        if ($kind === 'cover') Book::setCover($id, "covers/$name"); else Book::setFile($id, "books/$name", $orig, $ext);
        Response::success(Book::find($id), $kind === 'cover' ? 'Cover uploaded' : 'Book file uploaded');
    }

    /** Staff may always download; members only while they hold the book (digital lending). */
    public function download($user, $p): void
    {
        $id = (int) $p['id'];
        $raw = Book::raw($id);
        if (!$raw || !$raw['file_path']) Response::error('This book has no digital file', 404);
        if (!RoleMiddleware::isStaff($user)) {
            $st = Database::pdo()->prepare("SELECT COUNT(*) FROM borrowings WHERE book_id = ? AND member_id = ? AND status = 'issued'");
            $st->execute([$id, (int) $user['member_id']]);
            if (!(int) $st->fetchColumn()) Response::error('Borrow this book to access its file', 403);
        }
        $file = $this->safePath($raw['file_path']);
        if (!$file || !is_file($file)) Response::error('The file is missing on the server. Ask the librarian to upload it again.', 404);
        $mime = ['pdf' => 'application/pdf', 'txt' => 'text/plain', 'zip' => 'application/zip'][$raw['file_type']] ?? 'application/octet-stream';
        header('Content-Type: ' . $mime);
        header('Content-Length: ' . filesize($file));
        header('Content-Disposition: attachment; filename="' . rawurlencode($raw['file_name']) . '"');
        header('X-Content-Type-Options: nosniff');
        readfile($file);
        exit;
    }

    private function safePath(string $rel): ?string
    {
        $base = realpath(Database::config('upload_dir'));
        $full = realpath($base . '/' . $rel);
        return ($base && $full && str_starts_with($full, $base . DIRECTORY_SEPARATOR)) ? $full : null;
    }

    private function dbError(PDOException $e): void
    {
        $c = $e->errorInfo[1] ?? 0;
        if ($c === 1062) Response::error('A book with that ISBN already exists', 409, ['isbn' => 'ISBN already exists']);
        if ($c === 1451) Response::error('This book is referenced by borrowing records and cannot be deleted', 409);
        if ($c === 1452) Response::error('Selected category or publisher does not exist', 422);
        throw $e;
    }
}
