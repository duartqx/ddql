package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ExpressionsTest {

  @Test
  void buildsACaseExpression() {
    Case expression = new Case().whenThen(Predicates.gt("total", 10), ":pass").otherwise(":fail");

    assertStatementEquals(
        "select name, case when total > 10 then :pass else :fail end from users",
        Ddql.select("name", expression).from("users"));
  }

  @Test
  void buildsAnExistsExpression() {
    assertStatementEquals(
        "select exists (select 1 from users)",
        Ddql.select(Ddql.exists(Ddql.select(s -> s.from("users"), "1"))));
  }

  @Test
  void buildsDistinct() {
    assertStatementEquals(
        "select distinct name from users", Ddql.select(Ddql.distinct("name")).from("users"));

    assertStatementEquals(
        "select distinct name as n from users",
        Ddql.select(Predicates.as(Ddql.distinct("name"), "n")).from("users"));

    assertStatementEquals(
        "select distinct on (id) id, name from users",
        Ddql.select(Ddql.distinct("id").on("id"), "name").from("users"));
  }

  @Test
  void buildsTableStatement() {
    assertStatementEquals("table users", Ddql.table("users"));
  }

  @Test
  void buildsLateralSource() {
    assertStatementEquals(
        "select * from lateral (select id from users) as u",
        Ddql.select(
            s ->
                s.from(
                    Ddql.lateral(
                        Predicates.as(Ddql.select(sub -> sub.from("users"), "id"), "u")))));
  }

  @Test
  void buildsGroupingSets() {
    assertStatementEquals(
        "select region, product, sum(amount) from sales group by rollup (region, product)",
        Ddql.select("region", "product", Functions.sum("amount"))
            .from("sales")
            .groupBy(Ddql.rollup("region", "product")));

    assertStatementEquals(
        "select region, product from sales group by cube (region, product)",
        Ddql.select("region", "product").from("sales").groupBy(Ddql.cube("region", "product")));

    assertStatementEquals(
        "select region, product from sales group by grouping sets ((region, product), (region),"
            + " ())",
        Ddql.select("region", "product")
            .from("sales")
            .groupBy(
                Ddql.groupingSets(List.of("region", "product"), List.of("region"), List.of())));
  }

  @Test
  void validatesIdentifiers() {
    assertTrue(Predicates.isIdentifier("users"));
    assertFalse(Predicates.isIdentifier("users;"));
  }
}
