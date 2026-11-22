<?php
/** Shared CRUD behaviour for categories, authors and publishers. */
abstract class CrudController
{
    protected string $model;
    protected string $label;       // e.g. "Category"
    abstract protected function validate(array $d): void;

    public function index($user, $p): void
    {
        Response::success(($this->model)::all(Request::query('search')), "{$this->label} list retrieved successfully");
    }

    public function show($user, $p): void
    {
        $r = ($this->model)::find((int) $p['id']);
        $r ? Response::success($r, "{$this->label} retrieved successfully") : Response::error("{$this->label} not found", 404);
    }

    public function store($user, $p): void
    {
        $d = Request::body(); $this->validate($d);
        try { Response::success(($this->model)::create($d), "{$this->label} created successfully", 201); }
        catch (PDOException $e) { $this->dbError($e); }
    }

    public function update($user, $p): void
    {
        $id = (int) $p['id'];
        if (!($this->model)::find($id)) Response::error("{$this->label} not found", 404);
        $d = Request::body(); $this->validate($d);
        try { Response::success(($this->model)::update($id, $d), "{$this->label} updated successfully"); }
        catch (PDOException $e) { $this->dbError($e); }
    }

    public function destroy($user, $p): void
    {
        $id = (int) $p['id'];
        if (!($this->model)::find($id)) Response::error("{$this->label} not found", 404);
        try { ($this->model)::delete($id); Response::success(null, "{$this->label} deleted successfully"); }
        catch (PDOException $e) { $this->dbError($e); }
    }

    private function dbError(PDOException $e): void
    {
        $code = $e->errorInfo[1] ?? 0;
        if ($code === 1062) Response::error("A {$this->label} with that name already exists", 409);
        if ($code === 1451) Response::error("This {$this->label} is used by existing records and cannot be deleted", 409);
        throw $e;
    }
}
