package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CtesTest {

  @Test
  void buildsACte() {
    Select body =
        Ddql.select(Predicates.as("count(*)", "total"), "name").from("users").groupBy("name");

    Map<String, Statement> ctes = new LinkedHashMap<>();
    ctes.put("u", body);

    assertStatementEquals(
        "with u as (select count(*) as total, name from users group by name) select * from u where"
            + " u.total > 100",
        Ctes.with(ctes, () -> Ddql.select(s -> s.from("u").where(Predicates.gt("u.total", 100)))));
  }

  @Test
  void buildsAChainOfCtes() {
    Select body = Ddql.select(s -> s.from("users"), "id");

    Map<String, Statement> ctes = new LinkedHashMap<>();
    ctes.put("active_users", body);
    ctes.put("user_posts", Ddql.select(s -> s.from("posts"), "user_id"));

    assertStatementEquals(
        "with active_users as (select id from users), user_posts as (select user_id from posts)"
            + " select * from active_users",
        Ctes.with(ctes, () -> Ddql.select(s -> s.from("active_users"))));
  }

  @Test
  void buildsARecursiveCte() {
    Map<String, Statement> ctes = new LinkedHashMap<>();
    ctes.put("t", Ddql.select(Predicates.as("1", "n")).unionAll(Ddql.select("n + 1").from("t")));

    assertStatementEquals(
        "with recursive t as ((select 1 as n) union all (select n + 1 from t)) select * from t",
        Ctes.withRecursive(ctes, () -> Ddql.select(s -> s.from("t"))));
  }
}
