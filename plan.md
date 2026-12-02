# ddql plan

## Expr configuration strategy

`Expr` resolves values through a strategy held by a singleton config instead of the hardcoded `when`.

- New `ExprStrategy` interface, e.g. `fun resolve(value: Any?): String`. `Expr` delegates to the configured strategy, then runs the existing `isSafe` check.
- `DdqlConfig` singleton with the default strategy installed, so current users need no setup. Set it once at startup; document that it is global and must not change at runtime.
- `DefaultExprStrategy` keeps today's behavior: `String`, `Statement`, `Pair<*, *>` aliases, and `toString()` fallback, split into small handlers for a cleaner pattern.
- New `ddql-hibernate` artifact as a separate Gradle module, optional dependency; the core stays free of Hibernate and kotlin-reflect.
- `HibernateExprStrategy` resolves `KProperty1<*, *>` to a column name: `@Column(name)` when present, otherwise a configurable naming strategy (snake_case default), so `MyEntity::myField` becomes `my_field`.
- The Hibernate module adds `KProperty1` overloads for the DSL helpers: `eq`, `neq`, `gt`, `gte`, `lt`, `lte`, `as`, `in`, `isNull`, `isDistinctFrom`, `orderBy`, `groupBy`, `returning`, `columns`.
- Opt in with `DdqlConfig.strategy = HibernateExprStrategy(...)`. Every strategy output still passes `isSafe`; column names also get an identifier check.

## Set operations and recursive CTEs

- `union`, `union all`, `intersect`, `intersect all`, `except`, `except all` on `Select`, with parentheses per branch and a single `order by`/`limit` on the combined result.
- Needed by `with recursive`: anchor member plus `union [all]` recursive member. The current `RecursiveCte` cannot express this.
- Standalone `values (...)` and `table <table>` statements so they work as CTE bodies and set operation branches.

## Joins

- `cross join`, `cross join lateral`, `left join lateral ... on true`, `inner join lateral ... on ...`.
- `full join`, `join ... using (columns)`, `natural join`.
- `lateral (select ...) as alias` in `from`.

## Select coverage

- `distinct`, `distinct on (...)`.
- `limit`, `offset`, `fetch first/next ... rows only/with ties`.
- `order by ... nulls first/last`, `order by ... using operator`.
- `group by` grouping sets, `rollup`, `cube`; aggregate `filter (where ...)`.
- Window functions: `over (...)`, `partition by`, frame clauses, named `window`.
- Predicates: `between`, `like`/`ilike`, `in (subquery)`, `any`/`all`/`some`, casts `::`, `at time zone`, `collate`.
- Row locking: `for update`, `for no key update`, `for share`, `for key share`, `nowait`, `skip locked`.

## DML

- `update`: `set`, `from`, `where`, `returning`.
- `delete`: `using`, `where`, `returning`.
- `insert`: `default values`, `overriding`, conflict target `(columns) [where]` and `on constraint`, `do update ... where`, `do select [for ...] [where]` (PostgreSQL 19).
- Keep CTEs decoupled from DML: `Cte` already takes any `Statement` as a CTE body and as the primary statement, so `with(...)` already wraps `insert` and data-modifying CTE bodies. No `with` method goes into the DML builders; `update` and `delete` implement `Statement` and compose the same way.

## Out of scope

- `merge`, explicitly not supported.
- DDL, `copy`, `listen`/`notify`, `tablesample`, `search`/`cycle` until a concrete need appears.