<?php
class Category extends BaseModel
{
    protected static string $table = 'categories';
    protected static array $fillable = ['name', 'description'];
    protected static array $searchCols = ['x.name', 'x.description'];
    protected static string $listSql = 'SELECT x.id, x.name, x.description, (SELECT COUNT(*) FROM books b WHERE b.category_id = x.id) AS book_count FROM categories x';
}
