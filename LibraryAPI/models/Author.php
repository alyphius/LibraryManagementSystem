<?php
class Author extends BaseModel
{
    protected static string $table = 'authors';
    protected static array $fillable = ['name', 'bio'];
    protected static string $listSql = 'SELECT x.id, x.name, x.bio, (SELECT COUNT(*) FROM book_authors ba WHERE ba.author_id = x.id) AS book_count FROM authors x';
}
