package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BuildersTest {

  @Test
  void selectsAllColumns() {
    assertStatementEquals(
        "select * from users where id = :id",
        Ddql.select(s -> s.from("users").where(Predicates.eq("id"))));
  }

  @Test
  void addsAConditionToAFinishedQuery() {
    Select select =
        Ddql.select(s -> s.from("users").where(Predicates.eq("status")).limit(":limit"));
    Statement base = select.toQuery();
    select.where(Predicates.eq("name"));

    assertStatementEquals(
        "select * from users where ((status = :status) and (id = :id)) limit :limit",
        Ddql.where(base, Predicates.eq("id")));
    assertStatementEquals("select * from users where status = :status limit :limit", base);
  }

  @Test
  void selectsGivenColumns() {
    assertStatementEquals(
        "select id, name from users", Ddql.select(s -> s.from("users"), "id", "name"));
  }

  @Test
  void buildsAStatementFromASupplier() {
    assertEquals("select * from users", Ddql.stmt(() -> Ddql.select(s -> s.from("users"))));
  }

  @Test
  void groupsAndFilters() {
    assertStatementEquals(
        "select name, count(*) from users group by name having count(*) > 1",
        Ddql.select(
            s -> s.from("users").groupBy("name").having(Predicates.gt("count(*)", 1)),
            "name",
            "count(*)"));
  }

  @Test
  void ordersWithNullsPlacement() {
    assertStatementEquals(
        "select * from users order by name asc nulls last, total desc nulls first",
        Ddql.select(s -> s.from("users"))
            .orderBy(o -> o.asc("name").nulls(Nulls.LAST).desc("total").nulls(Nulls.FIRST)));
  }

  @Test
  void namesAWindow() {
    assertStatementEquals(
        "select * from users window w as (partition by dept)",
        Ddql.select(s -> s.from("users")).window("w", w -> w.partitionBy("dept")));
  }

  @Test
  void appliesAnOverClause() {
    assertStatementEquals(
        "row_number() over (partition by dept order by salary asc)",
        Ddql.over("row_number()", w -> w.partitionBy("dept").orderBy(o -> o.asc("salary"))));
  }

  @Test
  void appliesAWindowFrame() {
    assertStatementEquals(
        "sum(amount) over (order by id asc rows between unbounded preceding and current row)",
        Ddql.over(
            "sum(amount)",
            w ->
                w.orderBy(o -> o.asc("id"))
                    .rows(f -> f.between(Ddql.unboundedPreceding()).and(Ddql.currentRow()))));
  }

  @Test
  void limitsAndOffsets() {
    assertStatementEquals(
        "select * from users limit 10 offset 20",
        Ddql.select(s -> s.from("users").limit(10).offset(20)));
  }
}
