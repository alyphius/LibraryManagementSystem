<?php
class Router
{
    private array $routes = [];

    public function add(string $method, string $pattern, $handler, bool $auth = true, array $roles = []): void
    {
        $regex = '#^' . preg_replace('#\{(\w+)\}#', '(?P<$1>[^/]+)', $pattern) . '$#';
        $this->routes[] = compact('method', 'regex', 'handler', 'auth', 'roles');
    }

    public function dispatch(string $method, string $path): void
    {
        $pathMatched = false;
        foreach ($this->routes as $r) {
            if (!preg_match($r['regex'], $path, $m)) continue;
            $pathMatched = true;
            if ($r['method'] !== $method) continue;
            $params = array_filter($m, 'is_string', ARRAY_FILTER_USE_KEY);
            $user = null;
            if ($r['auth']) {
                $user = AuthMiddleware::handle();
                if ($r['roles']) RoleMiddleware::require($user, $r['roles']);
            }
            if (is_callable($r['handler']) && !is_array($r['handler'])) { ($r['handler'])($params); return; }
            [$class, $fn] = $r['handler'];
            (new $class())->$fn($user, $params);
            return;
        }
        $pathMatched ? Response::error('Method not allowed', 405) : Response::error('Endpoint not found', 404);
    }
}
