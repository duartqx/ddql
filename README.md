# DDQL

DDQL is a Kotlin DSL that builds SQL statement strings with named parameter placeholders. DDQL does not open database connections, bind parameter values, or execute statements.

## Requirements

- Kotlin 2.4.21
- JVM toolchain 25

## Installation

DDQL is available on [Maven Central](https://central.sonatype.com/artifact/io.github.duartqx/ddql) as `io.github.duartqx:ddql`.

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
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq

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
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Eq.eq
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

### Static base queries

`select { ... }` returns a finished query that never changes. Concurrent requests can share one query and add their own condition with `where`. The condition joins the condition of the base with `and`.

```kotlin
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.sql.Eq.eq
import io.github.duartqx.ddql.sql.where

val openVisits = select {
    from("visits")
    where(eq("state"))
    limit(":limit")
}

val sql = (openVisits where eq("zoo_id")).toStatementString()
```

Output:

```sql
select * from visits where ((state = :state) and (zoo_id = :zoo_id)) limit :limit
```

A `null` condition returns the base. In Java, `Select.toQuery()` returns the finished query and `Ddql.where(query, condition)` adds the condition. Build a static query after `DdqlConfig.useStrategy`.

### Common table expressions

```kotlin
import io.github.duartqx.ddql.select
import io.github.duartqx.ddql.stmt
import io.github.duartqx.ddql.sql.As.`as`
import io.github.duartqx.ddql.sql.Gt.gt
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

## JPA

The optional `ddql-jpa` module resolves entity classes to table names and Kotlin property references to column names.

```kotlin
dependencies {
    implementation("io.github.duartqx:ddql-jpa:<version>")
}
```

```kotlin
import io.github.duartqx.ddql.DdqlConfig
import io.github.duartqx.ddql.jpa.JpaExprStrategy
import io.github.duartqx.ddql.jpa.eq

DdqlConfig.useStrategy(JpaExprStrategy())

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

The strategy reads `@Table(name)` and `@Column(name)` when present. Otherwise it converts the class name to a pluralized snake_case table name and the property name to a snake_case column name. A property in a `values` call becomes its named parameter, such as `:created_at`. Pass a `TableNamingStrategy` or `ColumnNamingStrategy` to the constructor to change the conversion. `DdqlConfig.useStrategy` sets the global strategy at startup. A later call with the same strategy keeps the first one, and a call with a different strategy throws. Two `JpaExprStrategy` instances are the same when their naming strategies and converters have the same classes. `User::fullName.column` returns the column name and `User::class.table` returns the table name.

## Java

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

```java
Insert insert = Ddql.insert(i -> i.into("users").columns("email").values(":email"));

insert.onConflict("email").doUpdate(u -> u.set("name", u.excluded("name")));
```
