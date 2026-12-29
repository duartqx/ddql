package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.Filter.filter
import io.github.duartqx.ddql.sql.Gt.gt
import io.github.duartqx.ddql.sql.Neq.neq
import io.github.duartqx.ddql.sql.Over.over
import io.github.duartqx.ddql.stmt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SqlTest {
  @Test
  fun `select all columns`() {
    assertStatementEquals(
        "select * from users where id = :id",
        select {
          from("users")
          where(eq("id"))
        },
    )
  }

  @Test
  fun `select only id`() {
    assertStatementEquals(
        "select id from users where id = :id",
        select("id") {
          from("users")
          where(eq("id"))
        },
    )
  }

  @Test
  fun `select only id and name`() {
    assertStatementEquals(
        "select id, name from users where id = :id",
        select("id", "name") {
          from("users")
          where(eq("id"))
        },
    )
  }

  @Test
  fun `select distinct`() {
    assertStatementEquals(
        "select distinct name from users",
        select(distinct("name")) { from("users") },
    )
  }

  @Test
  fun `select distinct on one column`() {
    assertStatementEquals(
        "select distinct on (id) id, name from users",
        select(distinct("id") on "id", "name") { from("users") },
    )
  }

  @Test
  fun `select distinct on columns`() {
    assertStatementEquals(
        buildString {
          append("select distinct on (user_id, created_at) user_id, created_at, status ")
          append("from events order by user_id asc, created_at desc")
        },
        select(
            distinct("user_id").on("user_id", "created_at"),
            "created_at",
            "status",
        ) {
          from("events")
          orderBy {
            asc("user_id")
            desc("created_at")
          }
        },
    )
  }

  @Test
  fun `select only id and first_name alias filtering by id and neq name`() {
    assertStatementEquals(
        buildString {
          append("select id, name as first_name from users ")
          append("where ((id = :id) and (name != :name))")
        },
        select("id", "name" `as` "first_name") {
          from("users")
          where(eq("id") and neq("name"))
        },
    )
  }

  @Test
  fun `select only id and first_name alias filtering by id or name neq`() {
    assertStatementEquals(
        buildString {
          append("select id, name as first_name from users ")
          append("where ((id = :id) or (name != :name))")
        },
        select("id", "name" `as` "first_name") {
          from("users")
          where(eq("id") or neq("name"))
        },
    )
  }

  @Test
  fun `select all columns with join`() {
    assertStatementEquals(
        "select * from users as u join posts as p on p.user_id = u.id",
        select {
          from(("users" `as` "u"))
          join(inner("posts" `as` "p") on ("p.user_id" eq "u.id"))
        },
    )
  }

  @Test
  fun `select all columns join where`() {
    val expected = buildString {
      append("select * from users as u ")
      append("join posts as p on p.user_id = u.id ")
      append("where u.id = :uid")
    }

    assertStatementEquals(
        expected,
        select {
          from("users" `as` "u")
          join(inner("posts" `as` "p") on ("p.user_id" eq "u.id"))
          where("u.id" eq ":uid")
        },
    )

    assertStatementEquals(
        expected,
        select {
          from("users" `as` "u")
          join(inner("posts" `as` "p").on("p.user_id" eq "u.id"))
          where("u.id" eq ":uid")
        },
    )
  }

  @Test
  fun `select cross join`() {
    assertStatementEquals(
        "select * from users as u cross join orders as o",
        select {
          from("users" `as` "u")
          join(cross("orders" `as` "o"))
        },
    )
  }

  @Test
  fun `select cross join lateral`() {
    assertStatementEquals(
        buildString {
          append("select * from users as u ")
          append("cross join lateral (select * from orders where orders.user_id = u.id) as o")
        },
        select {
          from("users" `as` "u")
          join(
              crossLateral(
                  select {
                    from("orders")
                    where("orders.user_id" eq "u.id")
                  } `as` "o"
              )
          )
        },
    )
  }

  @Test
  fun `select left join lateral on true`() {
    assertStatementEquals(
        buildString {
          append("select * from users as u ")
          append("left join lateral (select * from orders where orders.user_id = u.id) as o ")
          append("on true")
        },
        select {
          from("users" `as` "u")
          join(
              leftLateral(
                  select {
                    from("orders")
                    where("orders.user_id" eq "u.id")
                  } `as` "o"
              ) on "true"
          )
        },
    )
  }

  @Test
  fun `select inner join lateral on condition`() {
    assertStatementEquals(
        buildString {
          append("select * from users as u ")
          append("join lateral (select * from orders where orders.status = :status) as o ")
          append("on o.id = u.id")
        },
        select {
          from("users" `as` "u")
          join(
              innerLateral(
                  select {
                    from("orders")
                    where("orders.status" eq ":status")
                  } `as` "o"
              ) on ("o.id" eq "u.id")
          )
        },
    )
  }

  @Test
  fun `select full join`() {
    assertStatementEquals(
        "select * from users as u full join orders as o on o.user_id = u.id",
        select {
          from("users" `as` "u")
          join(full("orders" `as` "o") on ("o.user_id" eq "u.id"))
        },
    )
  }

  @Test
  fun `select join using`() {
    assertStatementEquals(
        "select * from users join orders using (user_id, tenant_id)",
        select {
          from("users")
          join(inner("orders").using("user_id", "tenant_id"))
        },
    )
  }

  @Test
  fun `select natural join`() {
    assertStatementEquals(
        "select * from users natural join orders",
        select {
          from("users")
          join(natural("orders"))
        },
    )
  }

  @Test
  fun `select lateral from subquery`() {
    assertStatementEquals(
        "select * from lateral (select id from users) as u",
        select {
          from(lateral(select("id") { from("users") } `as` "u"))
        },
    )
  }

  @Test
  fun `simple cte select`() {
    assertStatementEquals(
        buildString {
          append("with u as (select count(*) as total, name from users group by name) ")
          append("select * from u where u.total > 100")
        },
        with(
            "u" `as`
                select("count(*)" `as` "total", "name") {
                  from("users")
                  groupBy("name")
                },
        ) {
          select {
            from("u")
            where("u.total" gt 100)
          }
        },
    )
  }

  @Test
  fun `cte names a select held in a local val`() {
    assertEquals(
        buildString {
          append("with u as (select count(*) as user_count, name from users group by name) ")
          append("select * from u where u.user_count > 100")
        },
        stmt {
          val user_count =
              select(count() `as` "user_count", "name") {
                from("users")
                groupBy("name")
              }

          with("u" `as` user_count) {
            select {
              from("u")
              where("u.user_count" gt 100)
            }
          }
        },
    )
  }

  @Test
  fun `cte name from an alias names the select held in a local val`() {
    assertEquals(
        buildString {
          append("with u as (select count(*) as user_count, name from users group by name) ")
          append("select * from u where u.user_count > 100")
        },
        stmt {
          val user_count =
              select(count() `as` "user_count", "name") {
                from("users")
                groupBy("name")
              }

          val u = alias("u")

          with(u `as` user_count) {
            select {
              from(u.name)
              where(u["user_count"] gt 100)
            }
          }
        },
    )
  }

  @Test
  fun `double cte select`() {
    assertStatementEquals(
        buildString {
          append("with u as (select count(*) as total, name from users group by name), ")
          append("top_u as (select * from u where u.total > 100) ")
          append("select * from top_u")
        },
        with(
            "u" `as`
                select("count(*)" `as` "total", "name") {
                  from("users")
                  groupBy("name")
                },
            "top_u" `as`
                select {
                  from("u")
                  where("u.total" gt 100)
                },
        ) {
          select { from("top_u") }
        },
    )
  }

  @Test
  fun `double cte with join`() {
    assertStatementEquals(
        buildString {
          append("with active_users as (select id, name from users where active = true), ")
          append("user_posts as (select user_id, count(*) as total from posts group by user_id) ")
          append("select * from active_users as u ")
          append("join user_posts as p on p.user_id = u.id ")
          append("where p.total > 10")
        },
        with(
            "active_users" `as`
                select("id", "name") {
                  from("users")
                  where("active" eq "true")
                },
            "user_posts" `as`
                select("user_id", "count(*)" `as` "total") {
                  from("posts")
                  groupBy("user_id")
                },
        ) {
          select {
            from("active_users" `as` "u")
            join(inner("user_posts" `as` "p") on ("p.user_id" eq "u.id"))
            where("p.total" gt 10)
          }
        },
    )
  }

  @Test
  fun `double cte with join using vals`() {
    assertEquals(
        buildString {
          append("with active_users as (select id, name from users where active = true), ")
          append("user_posts as (select user_id, count(*) as total from posts group by user_id) ")
          append("select * from active_users as u ")
          append("join user_posts as p on p.user_id = u.id ")
          append("where p.total > 10")
        },
        stmt {
          val active_users =
              select("id", "name") {
                from("users")
                where("active" eq "true")
              }

          val user_posts =
              select("user_id", "count(*)" `as` "total") {
                from("posts")
                groupBy("user_id")
              }

          with("active_users" `as` active_users, "user_posts" `as` user_posts) {
            select {
              from("active_users" `as` "u")
              join(inner("user_posts" `as` "p") on ("p.user_id" eq "u.id"))
              where("p.total" gt 10)
            }
          }
        },
    )
  }

  @Test
  fun `group by multiple columns`() {
    assertStatementEquals(
        "select name, city from users group by name, city",
        select("name", "city") {
          from("users")
          groupBy("name", "city")
        },
    )
  }

  @Test
  fun `group by rollup`() {
    assertStatementEquals(
        "select region, product, sum(amount) from sales group by rollup (region, product)",
        select("region", "product", "sum(amount)") {
          from("sales")
          groupBy(rollup("region", "product"))
        },
    )
  }

  @Test
  fun `group by cube`() {
    assertStatementEquals(
        "select region, product, sum(amount) from sales group by cube (region, product)",
        select("region", "product", "sum(amount)") {
          from("sales")
          groupBy(cube("region", "product"))
        },
    )
  }

  @Test
  fun `group by grouping sets`() {
    assertStatementEquals(
        buildString {
          append("select region, product from sales ")
          append("group by grouping sets ((region, product), (region), ())")
        },
        select("region", "product") {
          from("sales")
          groupBy(groupingSets(listOf("region", "product"), listOf("region"), emptyList<String>()))
        },
    )
  }

  @Test
  fun `aggregate filter`() {
    assertStatementEquals(
        "select count(*) filter (where active) from users",
        select("count(*)" filter "active") { from("users") },
    )
  }

  @Test
  fun `aggregate filter with condition`() {
    assertStatementEquals(
        "select count(*) filter (where status = :status) from users",
        select("count(*)" filter eq("status")) { from("users") },
    )
  }

  @Test
  fun `select aggregate functions`() {
    assertStatementEquals(
        "select count(*), count(id), sum(amount), avg(amount), min(amount), max(amount) from events",
        select(
            count(),
            count("id"),
            sum("amount"),
            avg("amount"),
            min("amount"),
            max("amount"),
        ) {
          from("events")
        },
    )
  }

  @Test
  fun `select ranking window functions`() {
    assertStatementEquals(
        buildString {
          append("select row_number() over (), rank() over (), dense_rank() over (), ")
          append("percent_rank() over (), cume_dist() over (), ntile(4) over () from events")
        },
        select(
            rowNumber() over {},
            rank() over {},
            denseRank() over {},
            percentRank() over {},
            cumeDist() over {},
            ntile(4) over {},
        ) {
          from("events")
        },
    )
  }

  @Test
  fun `select value window functions`() {
    assertStatementEquals(
        buildString {
          append("select lag(amount, 1, 0) over (), lead(amount, 1) over (), ")
          append("first_value(amount) over (), last_value(amount) over (), ")
          append("nth_value(amount, 2) over () from events")
        },
        select(
            lag("amount", 1, 0) over {},
            lead("amount", 1) over {},
            firstValue("amount") over {},
            lastValue("amount") over {},
            nthValue("amount", 2) over {},
        ) {
          from("events")
        },
    )
  }

  @Test
  fun `window offset default requires offset`() {
    assertFailsWith<IllegalArgumentException> { lag("amount", default = 0) }
    assertFailsWith<IllegalArgumentException> { lead("amount", default = 0) }
  }

  @Test
  fun `select window function with empty over`() {
    assertStatementEquals(
        "select row_number() over () from users",
        select(rowNumber() over {}) { from("users") },
    )
  }

  @Test
  fun `select window function with specification`() {
    val specification = window { partitionBy("department") }

    assertStatementEquals(
        "select rank() over (partition by department) from employees",
        select(rank() over specification) { from("employees") },
    )
  }

  @Test
  fun `select window function with partition and order`() {
    assertStatementEquals(
        "select rank() over (partition by department order by salary desc) from employees",
        select(
            rank() over
                {
                  partitionBy("department")
                  orderBy { desc("salary") }
                }
        ) {
          from("employees")
        },
    )
  }

  @Test
  fun `select window function with frame`() {
    assertStatementEquals(
        buildString {
          append("select sum(amount) over (")
          append("partition by user_id order by created_at asc ")
          append("rows between unbounded preceding and current row) from events")
        },
        select(
            sum("amount") over
                {
                  partitionBy("user_id")
                  orderBy { asc("created_at") }
                  rows { between(unboundedPreceding()) and currentRow() }
                },
        ) {
          from("events")
        },
    )
  }

  @Test
  fun `select named window`() {
    val ranked =
        window("ranked") {
          partitionBy("department")
          orderBy { desc("salary") }
        }

    assertStatementEquals(
        buildString {
          append("select name, rank() over ranked from employees ")
          append("window ranked as (partition by department order by salary desc)")
        },
        select("name", rank() over ranked) {
          from("employees")
          window(ranked)
        },
    )
  }

  @Test
  fun `simple select order by desc`() {
    assertStatementEquals(
        "select * from users order by created_at desc",
        select {
          from("users")
          orderBy { desc("created_at") }
        },
    )
  }

  @Test
  fun `simple select order by two fields`() {
    assertStatementEquals(
        "select * from users order by created_at desc, total asc",
        select {
          from("users")
          orderBy { desc("created_at") asc ("total") }
        },
    )
  }

  @Test
  fun `order by nulls first`() {
    assertStatementEquals(
        "select * from users order by created_at asc nulls first",
        select {
          from("users")
          orderBy { asc("created_at") nulls first }
        },
    )
  }

  @Test
  fun `order by nulls last`() {
    assertStatementEquals(
        "select * from users order by created_at desc nulls last",
        select {
          from("users")
          orderBy { desc("created_at") nulls last }
        },
    )
  }

  @Test
  fun `order by using operator`() {
    assertStatementEquals(
        "select * from users order by name using <",
        select {
          from("users")
          orderBy { using("name", "<") }
        },
    )
  }

  @Test
  fun `order by using operator with nulls`() {
    assertStatementEquals(
        "select * from users order by name using < nulls last",
        select {
          from("users")
          orderBy { using("name", "<") nulls last }
        },
    )
  }

  @Test
  fun `order by multiple nulls placements`() {
    assertStatementEquals(
        "select * from users order by created_at asc nulls first, total desc nulls last",
        select {
          from("users")
          orderBy {
            asc("created_at") nulls first
            desc("total") nulls last
          }
        },
    )
  }

  @Test
  fun `select limit`() {
    assertStatementEquals(
        "select * from users limit 10",
        select {
          from("users")
          limit(10)
        },
    )
  }

  @Test
  fun `select offset`() {
    assertStatementEquals(
        "select * from users offset 20",
        select {
          from("users")
          offset(20)
        },
    )
  }

  @Test
  fun `select limit and offset`() {
    assertStatementEquals(
        "select * from users limit 10 offset 20",
        select {
          from("users")
          limit(10)
          offset(20)
        },
    )
  }

  @Test
  fun `select fetch first rows only`() {
    assertStatementEquals(
        "select * from users order by created_at desc fetch first 10 rows only",
        select {
          from("users")
          orderBy { desc("created_at") }
          fetch(first(10).only())
        },
    )
  }

  @Test
  fun `select fetch next rows with ties`() {
    assertStatementEquals(
        "select * from users order by total asc fetch next 5 rows with ties",
        select {
          from("users")
          orderBy { asc("total") }
          fetch(next(5).withTies())
        },
    )
  }

  @Test
  fun `select for update`() {
    assertStatementEquals(
        "select * from users where id = :id for update",
        select {
          from("users")
          where("id" eq ":id")
          lock(forUpdate())
        },
    )
  }

  @Test
  fun `select for no key update nowait`() {
    assertStatementEquals(
        "select * from users for no key update nowait",
        select {
          from("users")
          lock(forNoKeyUpdate().nowait())
        },
    )
  }

  @Test
  fun `select for share skip locked`() {
    assertStatementEquals(
        "select * from users order by id asc limit 1 for share skip locked",
        select {
          from("users")
          orderBy { asc("id") }
          limit(1)
          lock(forShare().skipLocked())
        },
    )
  }

  @Test
  fun `select for key share`() {
    assertStatementEquals(
        "select * from users for key share",
        select {
          from("users")
          lock(forKeyShare())
        },
    )
  }

  @Test
  fun `row lock rejects nowait with skip locked`() {
    assertFailsWith<IllegalStateException> { forUpdate().nowait().skipLocked() }
  }

  @Test
  fun `complex query with 3 ctes, inner join, left join and order by`() {
    assertStatementEquals(
        buildString {
          append("with cte1 as (select id, created_at from table1), ")
          append("cte2 as (select id, total from table2), ")
          append("cte3 as (select id from table3) ")
          append("select * from cte1 as c1 ")
          append("join cte2 as c2 on c2.id = c1.id ")
          append("left join cte3 as c3 on c3.id = c1.id ")
          append("order by created_at desc, total asc")
        },
        with(
            "cte1" `as` select("id", "created_at") { from("table1") },
            "cte2" `as` select("id", "total") { from("table2") },
            "cte3" `as` select("id") { from("table3") },
        ) {
          select {
            from("cte1" `as` "c1")
            join(inner("cte2" `as` "c2") on ("c2.id" eq "c1.id"))
            join(left("cte3" `as` "c3") on ("c3.id" eq "c1.id"))
            orderBy { desc("created_at") asc ("total") }
          }
        },
    )
  }

  @Test
  fun `select accepts case`() {
    assertStatementEquals(
        buildString {
          append("select name, ")
          append("case when total > 10 then :pass else :fail end ")
          append("from users")
        },
        select(
            "name",
            case {
              `when`("total" gt 10) then ":pass"
              `else`(":fail")
            },
        ) {
          from("users")
        },
    )
  }

  @Test
  fun `select exists`() {
    assertStatementEquals(
        "select exists (select 1 from users)",
        select(exists(select(1) { from("users") })),
    )
  }

  @Test
  fun `select scalar subquery`() {
    assertStatementEquals(
        "select id, (select count(*) from orders) as order_count from users",
        select("id", scalar(select(count()) { from("orders") }) `as` "order_count") {
          from("users")
        },
    )
  }

  @Test
  fun `having compares with a scalar subquery`() {
    assertStatementEquals(
        buildString {
          append("select name, count(*) from users group by name ")
          append("having count(*) > (select avg(total) from user_totals)")
        },
        select("name", count()) {
          from("users")
          groupBy("name")
          having(count() gt scalar(select(avg("total")) { from("user_totals") }))
        },
    )
  }

  @Test
  fun `select coalesce`() {
    assertStatementEquals(
        "select coalesce(served_at, updated_at, created_at) as fed_at from feedings",
        select(coalesce("served_at", "updated_at", "created_at") `as` "fed_at") {
          from("feedings")
        },
    )
  }

  @Test
  fun `coalesce requires at least one expression`() {
    assertFailsWith<IllegalArgumentException> { coalesce() }
  }

  @Test
  fun `where compares with current_timestamp`() {
    assertStatementEquals(
        "select id from permits where expires_at > current_timestamp",
        select("id") {
          from("permits")
          where("expires_at" gt currentTimestamp())
        },
    )
  }

  @Test
  fun `where compares with a scalar subquery`() {
    assertStatementEquals(
        "select id from orders where amount > (select avg(amount) from orders where status = :status)",
        select("id") {
          from("orders")
          where(
              "amount" gt
                  scalar(
                      select(avg("amount")) {
                        from("orders")
                        where(eq("status"))
                      }
                  )
          )
        },
    )
  }

  @Test
  fun `select not exists`() {
    assertStatementEquals(
        "select not exists (select 1 from users)",
        select(!exists(select(1) { from("users") })),
    )
  }

  @Test
  fun `select union`() {
    assertStatementEquals(
        "(select id from users) union (select id from admins)",
        select("id") { from("users") } union select("id") { from("admins") },
    )
  }

  @Test
  fun `select union all`() {
    assertStatementEquals(
        "(select id from users) union all (select id from admins)",
        select("id") { from("users") } unionAll select("id") { from("admins") },
    )
  }

  @Test
  fun `select union with order by and limit`() {
    assertStatementEquals(
        "(select id from users) union (select id from admins) order by id asc limit 10",
        (select("id") { from("users") } union select("id") { from("admins") })
            .orderBy { asc("id") }
            .limit(10),
    )
  }

  @Test
  fun `select union all with offset`() {
    assertStatementEquals(
        "(select id from users) union all (select id from admins) limit 10 offset 5",
        (select("id") { from("users") } unionAll select("id") { from("admins") })
            .limit(10)
            .offset(5),
    )
  }

  @Test
  fun `select intersect`() {
    assertStatementEquals(
        "(select id from users) intersect (select id from admins)",
        select("id") { from("users") } intersect select("id") { from("admins") },
    )
  }

  @Test
  fun `select intersect all`() {
    assertStatementEquals(
        "(select id from users) intersect all (select id from admins)",
        select("id") { from("users") } intersectAll select("id") { from("admins") },
    )
  }

  @Test
  fun `select except`() {
    assertStatementEquals(
        "(select id from users) except (select id from admins)",
        select("id") { from("users") } except select("id") { from("admins") },
    )
  }

  @Test
  fun `select except all with order by and limit`() {
    assertStatementEquals(
        "(select id from users) except all (select id from admins) order by id asc limit 10",
        (select("id") { from("users") } exceptAll select("id") { from("admins") })
            .orderBy { asc("id") }
            .limit(10),
    )
  }

  @Test
  fun `with recursive anchor and union all member`() {
    assertStatementEquals(
        "with recursive t as ((select 1 as n) union all (select n + 1 from t)) select * from t",
        withRecursive("t" `as` (select(1 `as` "n") unionAll select("n + 1") { from("t") })) {
          select { from("t") }
        },
    )
  }

  @Test
  fun `with recursive column list and union member`() {
    assertStatementEquals(
        "with recursive t(n) as ((select 1) union (select n + 1 from t)) select * from t",
        withRecursive("t(n)" `as` (select(1) union select("n + 1") { from("t") })) {
          select { from("t") }
        },
    )
  }

  @Test
  fun `values as cte body`() {
    assertStatementEquals(
        "with t as (values (1, 2)) select * from t",
        with("t" `as` values(1, 2)) { select { from("t") } },
    )
  }

  @Test
  fun `values with multiple rows`() {
    assertStatementEquals(
        "values (1, 2), (3, 4)",
        values(1, 2).add(3, 4),
    )
  }

  @Test
  fun `values as union branch`() {
    assertStatementEquals(
        "(values (1, 2)) union (values (3, 4))",
        values(1, 2) union values(3, 4),
    )
  }

  @Test
  fun `select from subquery`() {
    assertStatementEquals(
        "select * from (select id from users) as u",
        select {
          from(select("id") { from("users") } `as` "u")
        },
    )
  }

  @Test
  fun `select from subquery without alias`() {
    assertStatementEquals(
        "select * from (select id from users)",
        select { from(select("id") { from("users") }) },
    )
  }

  @Test
  fun `select from values`() {
    assertStatementEquals(
        "select * from (values (1, 2)) as t",
        select { from(values(1, 2) `as` "t") },
    )
  }

  @Test
  fun `select from table`() {
    assertStatementEquals(
        "select * from (table users) as u",
        select { from(table("users") `as` "u") },
    )
  }

  @Test
  fun `select from set operation`() {
    assertStatementEquals(
        "select * from ((select id from users) union (select id from admins)) as u",
        select {
          from((select("id") { from("users") } union select("id") { from("admins") }) `as` "u")
        },
    )
  }

  @Test
  fun `table as cte body`() {
    assertStatementEquals(
        "with t as (table users) select * from t",
        with("t" `as` table("users")) { select { from("t") } },
    )
  }

  @Test
  fun `table as union branch`() {
    assertStatementEquals(
        "(table users) union (table admins)",
        table("users") union table("admins"),
    )
  }

  @Test
  fun `select union of three branches`() {
    assertStatementEquals(
        "((select id from users) union (select id from admins)) union all (select id from guests)",
        select("id") { from("users") } union
            select("id") { from("admins") } unionAll
            select("id") { from("guests") },
    )
  }
}
