package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SetsTest {

  private static Select users() {
    return Ddql.select(s -> s.from("users"), "id");
  }

  private static Select admins() {
    return Ddql.select(s -> s.from("admins"), "id");
  }

  @Test
  void combinesWithUnion() {
    assertStatementEquals(
        "(select id from users) union (select id from admins)", users().union(admins()));

    assertStatementEquals(
        "(select id from users) union all (select id from admins)", users().unionAll(admins()));
  }

  @Test
  void combinesWithIntersectAndExcept() {
    assertStatementEquals(
        "(select id from users) intersect (select id from admins)", users().intersect(admins()));

    assertStatementEquals(
        "(select id from users) intersect all (select id from admins)",
        users().intersectAll(admins()));

    assertStatementEquals(
        "(select id from users) except (select id from admins)", users().except(admins()));

    assertStatementEquals(
        "(select id from users) except all (select id from admins)", users().exceptAll(admins()));
  }

  @Test
  void ordersAndLimitsTheCombinedResult() {
    assertStatementEquals(
        "(select id from users) union (select id from admins) order by id asc limit 10",
        users().union(admins()).orderBy(o -> o.asc("id")).limit(10));

    assertStatementEquals(
        "(select id from users) union all (select id from admins) limit 10 offset 5",
        users().unionAll(admins()).limit(10).offset(5));
  }

  @Test
  void rejectsABranchThatLocksRows() {
    Select locked = users().lock(Locks.forUpdate());

    assertThrows(IllegalStateException.class, () -> locked.union(admins()).toStatementString());
    assertThrows(IllegalStateException.class, () -> admins().union(locked).toStatementString());
  }
}
