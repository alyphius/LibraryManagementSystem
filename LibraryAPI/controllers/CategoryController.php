<?php
class CategoryController extends CrudController
{
    protected string $model = Category::class;
    protected string $label = 'Category';
    protected function validate(array $d): void { (new Validator($d))->required(['name'])->max('name', 100)->max('description', 255)->validate(); }
}
