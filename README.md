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

### Java

`Ddql` holds the static entry points and `Predicates` holds the comparison helpers. A statement block is a `java.util.function.Consumer`, so a builder opens with a lambda and the call returns the builder.

```java
import io.github.duartqx.ddql.Ddql;
import io.github.duartqx.ddql.Predicates;

String sql = Ddql.stmt(() ->
    Ddql.select(
        s -> s.from("users").where(Predicates.eq("id")),
        "id", Predicates.as("name", "user_name")));
```

`sql` contains:

```sql
select id, name as user_name from users where id = :id
```

`Ddql.orderBy`, `Ddql.onConflict`, `Ddql.window`, and `Ddql.over` take the block for the clause they build. `Ddql.unboundedPreceding`, `Ddql.unboundedFollowing`, `Ddql.currentRow`, `Ddql.preceding`, and `Ddql.following` build the frame bounds. `ddql-hibernate` resolves Kotlin property references, so the module has no Java API.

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

## Hibernate

The optional `ddql-hibernate` module resolves entity classes to table names and Kotlin property references to column names.

```kotlin
dependencies {
    implementation("io.github.duartqx:ddql-hibernate:<version>")
}
```

```kotlin
import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.hibernate.HibernateExprStrategy
import io.github.duartqx.ddql.hibernate.eq

DdqlConfig.strategy = HibernateExprStrategy()

val query = stmt {
    select(User::id) {
        from(User::class)
        where(User::fullName eq ":name")
    }
}

val insert = stmt {
    insert {
        into(User::class)
        columns(User::createdAt, User::fullName)
        values(User::createdAt, User::fullName)
    }
}
```

The strategy reads `@Table(name)` and `@Column(name)` when present. Otherwise it converts the class name to a pluralized snake_case table name and the property name to a snake_case column name. A property in a `values` call becomes its named parameter, such as `:created_at`. Pass a `TableNamingStrategy` or `ColumnNamingStrategy` to the constructor to change the conversion. `DdqlConfig.strategy` is global and belongs to startup.

## Publishing

The build publishes `io.github.duartqx:ddql` and `io.github.duartqx:ddql-hibernate` with the same version.

Local publish:

```bash
make localpub
```

The artifacts go to `/tmp/m2`.

Maven Central publish:

```bash
CENTRAL_PORTAL_USERNAME=<token username> \
CENTRAL_PORTAL_PASSWORD=<token password> \
GPG_SIGNING_KEY="<armored private key>" \
GPG_SIGNING_PASSWORD=<key passphrase> \
./gradlew publishAggregationToCentralPortal -Pversion=<release>
```

The four values come from the CI secret store. No secret belongs in the repository.

The GPG public key must be published to a keyserver before the deployment. The Central Portal namespace must be verified for `io.github.duartqx`. The deployment uses `USER_MANAGED`, so it must be released in the Central Portal after validation. A release version is required, and `SNAPSHOT` versions are rejected.

## Development

```bash
./gradlew test
./gradlew spotlessCheck
```
