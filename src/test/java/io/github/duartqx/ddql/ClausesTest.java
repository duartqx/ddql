package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;

import org.junit.jupiter.api.Test;

class ClausesTest {

  @Test
  void locksRows() {
    assertStatementEquals(
        "select * from users where id = :id for update",
        Ddql.select(s -> s.from("users").where(Predicates.eq("id")).lock(Locks.forUpdate())));

    assertStatementEquals(
        "select * from users for no key update nowait",
        Ddql.select(s -> s.from("users").lock(Locks.forNoKeyUpdate().nowait())));

    assertStatementEquals(
        "select * from users for share", Ddql.select(s -> s.from("users").lock(Locks.forShare())));

    assertStatementEquals(
        "select * from users for key share skip locked",
        Ddql.select(s -> s.from("users").lock(Locks.forKeyShare().skipLocked())));
  }

  @Test
  void fetchesRows() {
    assertStatementEquals(
        "select * from users order by created_at desc fetch first 10 rows only",
        Ddql.select(
            s ->
                s.from("users")
                    .orderBy(o -> o.desc("created_at"))
                    .fetch(Fetches.first(10).only())));

    assertStatementEquals(
        "select * from users order by total asc fetch next 5 rows with ties",
        Ddql.select(
            s -> s.from("users").orderBy(o -> o.asc("total")).fetch(Fetches.next(5).withTies())));
  }
}
