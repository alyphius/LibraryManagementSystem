<?php
class AuthorController extends CrudController
{
    protected string $model = Author::class;
    protected string $label = 'Author';
    protected function validate(array $d): void { (new Validator($d))->required(['name'])->max('name', 150)->validate(); }
}
