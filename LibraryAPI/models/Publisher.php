<?php
class Publisher extends BaseModel
{
    protected static string $table = 'publishers';
    protected static array $fillable = ['name', 'address', 'phone', 'email'];
    protected static array $searchCols = ['x.name', 'x.email'];
    protected static string $listSql = 'SELECT x.id, x.name, x.address, x.phone, x.email, (SELECT COUNT(*) FROM books b WHERE b.publisher_id = x.id) AS book_count FROM publishers x';
}
