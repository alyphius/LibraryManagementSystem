<?php
class PublisherController extends CrudController
{
    protected string $model = Publisher::class;
    protected string $label = 'Publisher';
    protected function validate(array $d): void { (new Validator($d))->required(['name'])->max('name', 150)->email('email', false)->max('address', 255)->validate(); }
}
