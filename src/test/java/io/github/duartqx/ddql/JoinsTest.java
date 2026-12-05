package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;

import org.junit.jupiter.api.Test;

class JoinsTest {

  @Test
  void joinsWithOn() {
    assertStatementEquals(
        "select * from users as u join posts as p on p.user_id = u.id",
        Ddql.select(
            s ->
                s.from(Predicates.as("users", "u"))
                    .join(
                        Joins.inner(Predicates.as("posts", "p"))
                            .on(Predicates.eq("p.user_id", "u.id")))));
  }

  @Test
  void joinsWithUsing() {
    assertStatementEquals(
        "select * from users left join orders using (user_id, tenant_id)",
        Ddql.select(s -> s.from("users").join(Joins.left("orders").using("user_id", "tenant_id"))));
  }

  @Test
  void joinsRightFullAndNatural() {
    assertStatementEquals(
        "select * from users right join orders on orders.user_id = users.id",
        Ddql.select(
            s ->
                s.from("users")
                    .join(Joins.right("orders").on(Predicates.eq("orders.user_id", "users.id")))));

    assertStatementEquals(
        "select * from users full join orders on orders.user_id = users.id",
        Ddql.select(
            s ->
                s.from("users")
                    .join(Joins.full("orders").on(Predicates.eq("orders.user_id", "users.id")))));

    assertStatementEquals(
        "select * from users natural join orders",
        Ddql.select(s -> s.from("users").join(Joins.natural("orders"))));
  }

  @Test
  void joinsCross() {
    assertStatementEquals(
        "select * from users cross join orders",
        Ddql.select(s -> s.from("users").join(Joins.cross("orders"))));
  }

  @Test
  void joinsLateral() {
    assertStatementEquals(
        "select * from users as u join lateral (select * from orders where orders.user_id ="
            + " u.id) as o on true",
        Ddql.select(
            s ->
                s.from(Predicates.as("users", "u"))
                    .join(
                        Joins.innerLateral(
                                Predicates.as(
                                    Ddql.select(
                                        sub ->
                                            sub.from("orders")
                                                .where(Predicates.eq("orders.user_id", "u.id"))),
                                    "o"))
                            .on(true))));

    assertStatementEquals(
        "select * from users as u cross join lateral (select * from orders where orders.user_id ="
            + " u.id) as o",
        Ddql.select(
            s ->
                s.from(Predicates.as("users", "u"))
                    .join(
                        Joins.crossLateral(
                            Predicates.as(
                                Ddql.select(
                                    sub ->
                                        sub.from("orders")
                                            .where(Predicates.eq("orders.user_id", "u.id"))),
                                "o")))));
  }
}
