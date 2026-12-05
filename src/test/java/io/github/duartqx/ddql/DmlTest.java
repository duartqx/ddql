package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DmlTest {

  @Test
  void insertsValues() {
    assertStatementEquals(
        "insert into users (first_name, last_name) values (:first_name, :last_name)",
        Ddql.insert(
            i ->
                i.into("users")
                    .columns("first_name", "last_name")
                    .values(":first_name", ":last_name")));
  }

  @Test
  void insertsFromASelect() {
    assertStatementEquals(
        "insert into users (first_name, last_name) select first_name, last_name from users where"
            + " id = :id",
        Ddql.insert(
            i ->
                i.into("users")
                    .columns("first_name", "last_name")
                    .from(
                        () ->
                            Ddql.select(
                                s -> s.from("users").where(Predicates.eq("id")),
                                "first_name",
                                "last_name"))));
  }

  @Test
  void insertsOnConflictDoNothing() {
    assertStatementEquals(
        "insert into users (email) values (:email) on conflict (email) do nothing",
        Ddql.onConflict(
            Ddql.insert(i -> i.into("users").columns("email").values(":email")),
            c -> c.doNothing(),
            "email"));
  }

  @Test
  void insertsOnConflictDoUpdate() {
    assertStatementEquals(
        "insert into users (email, name) values (:email, :name) on conflict (email) do update set"
            + " name = excluded.name where users.active = true",
        Ddql.onConflict(
            Ddql.insert(i -> i.into("users").columns("email", "name").values(":email", ":name")),
            c ->
                c.doUpdate(
                    u ->
                        u.set("name", u.excluded("name"))
                            .where(Predicates.eq("users.active", true))),
            "email"));
  }

  @Test
  void insertsOnConflictOnConstraint() {
    assertStatementEquals(
        "insert into users (email) values (:email) on conflict on constraint users_email_key do"
            + " nothing",
        Ddql.onConflict(
            Ddql.insert(i -> i.into("users").columns("email").values(":email")),
            c -> c.onConstraint("users_email_key").doNothing()));
  }

  @Test
  void insertsOnConflictDoSelect() {
    assertStatementEquals(
        "insert into users (email) values (:email) on conflict (email) do select for update",
        Ddql.onConflict(
            Ddql.insert(i -> i.into("users").columns("email").values(":email")),
            c -> c.doSelect(s -> s.forUpdate()),
            "email"));
  }

  @Test
  void updatesColumns() {
    assertStatementEquals(
        "update users set first_name = :first_name, last_name = :last_name",
        Ddql.update(
            "users", u -> u.set("first_name", ":first_name").set("last_name", ":last_name")));
  }

  @Test
  void updatesFromWhere() {
    assertStatementEquals(
        "update users set first_name = :first_name from admins where users.id = admins.id",
        Ddql.update(
            "users",
            u ->
                u.set("first_name", ":first_name")
                    .from("admins")
                    .where(Predicates.eq("users.id", "admins.id"))));
  }

  @Test
  void deletesRows() {
    assertStatementEquals(
        "delete from users where id = :id",
        Ddql.delete("users", d -> d.where(Predicates.eq("id"))));
  }

  @Test
  void deletesUsingSources() {
    assertStatementEquals(
        "delete from users using admins, roles where users.id = admins.id",
        Ddql.delete(
            "users",
            d -> d.using("admins", "roles").where(Predicates.eq("users.id", "admins.id"))));
  }

  @Test
  void rejectsAnInsertWithoutColumns() {
    assertThrows(
        IllegalStateException.class, () -> Ddql.insert(i -> i.into("users")).toStatementString());
  }
}
