package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;

import org.junit.jupiter.api.Test;

class FunctionsTest {

  @Test
  void buildsAggregateFunctions() {
    assertStatementEquals(
        "select count(*), count(id), sum(amount), avg(amount), min(amount), max(amount) from"
            + " events",
        Ddql.select(
                Functions.count(),
                Functions.count("id"),
                Functions.sum("amount"),
                Functions.avg("amount"),
                Functions.min("amount"),
                Functions.max("amount"))
            .from("events"));
  }

  @Test
  void buildsRankingFunctions() {
    assertStatementEquals(
        "select row_number() over (), rank() over (), dense_rank() over (), percent_rank() over (),"
            + " cume_dist() over (), ntile(4) over () from events",
        Ddql.select(
                Ddql.over(Functions.rowNumber(), w -> {}),
                Ddql.over(Functions.rank(), w -> {}),
                Ddql.over(Functions.denseRank(), w -> {}),
                Ddql.over(Functions.percentRank(), w -> {}),
                Ddql.over(Functions.cumeDist(), w -> {}),
                Ddql.over(Functions.ntile(4), w -> {}))
            .from("events"));
  }

  @Test
  void buildsValueFunctions() {
    assertStatementEquals(
        "select lag(amount, 1, 0) over (), lead(amount, 1) over (), first_value(amount) over (),"
            + " last_value(amount) over (), nth_value(amount, 2) over () from events",
        Ddql.select(
                Ddql.over(Functions.lag("amount", 1, 0), w -> {}),
                Ddql.over(Functions.lead("amount", 1), w -> {}),
                Ddql.over(Functions.firstValue("amount"), w -> {}),
                Ddql.over(Functions.lastValue("amount"), w -> {}),
                Ddql.over(Functions.nthValue("amount", 2), w -> {}))
            .from("events"));
  }

  @Test
  void buildsAScalarSubquery() {
    assertStatementEquals(
        "select id, (select count(*) from orders) from users",
        Ddql.select("id", Functions.scalar(Ddql.select(Functions.count()).from("orders")))
            .from("users"));
  }

  @Test
  void buildsCoalesceAndCurrentTimestamp() {
    assertStatementEquals(
        "select coalesce(served_at, current_timestamp) from feedings",
        Ddql.select(Functions.coalesce("served_at", Functions.currentTimestamp()))
            .from("feedings"));
  }

  @Test
  void buildsPlainValueFunctions() {
    assertStatementEquals(
        "select lag(amount) over (order by id asc) from events",
        Ddql.select(Ddql.over(Functions.lag("amount"), w -> w.orderBy(o -> o.asc("id"))))
            .from("events"));
  }
}
