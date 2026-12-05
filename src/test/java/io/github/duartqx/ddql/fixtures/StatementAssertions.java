package io.github.duartqx.ddql.fixtures;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.duartqx.ddql.interfaces.Statement;

public final class StatementAssertions {
  private StatementAssertions() {}

  public static void assertStatementEquals(String expected, Statement actual) {
    assertEquals(expected, actual.toStatementString());
  }
}
