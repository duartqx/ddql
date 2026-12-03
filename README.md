# DDQL

DDQL is a Kotlin DSL that builds SQL statement strings with named parameter placeholders. DDQL does not open database connections, bind parameter values, or execute statements.

## Requirements

- Kotlin 2.4.21
- JVM toolchain 25

## Installation

The Gradle publication uses the coordinates `io.github.duartqx:ddql:<version>`. The version comes from the Gradle `version` property and defaults to `SNAPSHOT`.

```kotlin
dependencies {
    implementation("io.github.duartqx:ddql:<version>")
}
```

## Usage

```kotlin
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq

val sql = stmt {
    select("id", "name" `as` "user_name") {
        from("users")
        where(eq("id"))
    }
}
```

`sql` contains:

```sql
select id, name as user_name from users where id = :id
```

Every statement builder implements `Statement`. Call `toStatementString()` on a builder, or wrap the builder in `stmt { ... }` to get a string.

### Joins

```kotlin
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Eq.eq
import io.github.duartqx.ddql.sql.inner

val sql = stmt {
    select {
        from("users" `as` "u")
        join(inner("posts" `as` "p") on ("p.user_id" eq "u.id"))
        where("u.id" eq ":uid")
    }
}
```

Output:

```sql
select * from users as u join posts as p on p.user_id = u.id where u.id = :uid
```

### Common table expressions

```kotlin
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.expr.As.`as`
import io.github.duartqx.ddql.expr.Gt.gt
import io.github.duartqx.ddql.sql.with

val sql = stmt {
    with("u" `as` select("count(*)" `as` "total", "name") {
        from("users")
        groupBy("name")
    }) {
        select {
            from("u")
            where("u.total" gt 100)
        }
    }
}
```

Output:

```sql
with u as (select count(*) as total, name from users group by name) select * from u where u.total > 100
```

### INSERT

```kotlin
import io.github.duartqx.ddql.insert
import io.github.duartqx.ddql.stmt

val sql = stmt {
    insert {
        into("users")
        columns("first_name", "last_name")
        values(":first_name", ":last_name")
        onConflict { doNothing() }
    }
}
```

Output:

```sql
insert into users (first_name, last_name) values (:first_name, :last_name) on conflict do nothing
```

## Parameters and expression safety

DDQL writes named placeholders such as `:id`. Helpers such as `eq("id")` add the colon. Infix comparisons such as `"id" eq ":id"` need the colon in the argument. Bind the values with the database driver.

Expressions reject SQL comments, semicolons, and raw single-quoted literals. DDQL throws `IllegalArgumentException` when it finds one of these forms. Use named placeholders for values.

## Development

```bash
./gradlew test
./gradlew spotlessCheck
./gradlew publishToMavenLocal
```
