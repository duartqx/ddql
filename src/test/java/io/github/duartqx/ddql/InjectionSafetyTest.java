package io.github.duartqx.ddql;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class InjectionSafetyTest {

  @Test
  void rejectsARawStringLiteral() {
    assertThrows(IllegalArgumentException.class, () -> Predicates.neq("name", "'maria'"));
  }

  @Test
  void rejectsAStackedQuery() {
    assertThrows(
        IllegalArgumentException.class,
        () -> Predicates.eq("name", "admin'; DROP TABLE users; --"));
  }

  @Test
  void rejectsACommentTruncation() {
    assertThrows(IllegalArgumentException.class, () -> Predicates.neq("name", "admin'--"));
  }

  @Test
  void rejectsATautology() {
    assertThrows(IllegalArgumentException.class, () -> Predicates.neq("password", "' OR '1'='1"));
  }

  @Test
  void rejectsAUnionBasedInjection() {
    assertThrows(
        IllegalArgumentException.class,
        () -> Predicates.eq("name").and("' union select credit_card from payments --"));
  }
}
