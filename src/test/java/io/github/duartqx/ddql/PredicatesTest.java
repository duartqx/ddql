package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PredicatesTest {

  @Test
  void comparesWithNamedParameters() {
    assertStatementEquals("id = :id", Predicates.eq("id"));
    assertStatementEquals("name != :name", Predicates.neq("name"));
    assertStatementEquals("age > :age", Predicates.gt("age"));
  }

  @Test
  void comparesWithValues() {
    assertStatementEquals("age > 18", Predicates.gt("age", 18));
    assertStatementEquals("age < 65", Predicates.lt("age", 65));
    assertStatementEquals("age >= 18", Predicates.gte("age", 18));
    assertStatementEquals("age <= 65", Predicates.lte("age", 65));
  }

  @Test
  void checksNullness() {
    assertStatementEquals("email is null", Predicates.isNull("email"));
    assertStatementEquals("email is not null", Predicates.isNotNull("email"));
  }

  @Test
  void matchesPatterns() {
    assertStatementEquals("name like :pattern", Predicates.like("name", ":pattern"));
    assertStatementEquals("name ilike :pattern", Predicates.ilike("name", ":pattern"));
  }

  @Test
  void checksRanges() {
    assertStatementEquals("age between :low and :high", Predicates.between("age", ":low", ":high"));
  }

  @Test
  void checksMembership() {
    assertStatementEquals("id in (:ids)", Predicates.in("id", ":ids"));
  }

  @Test
  void comparesABoundList() {
    assertStatementEquals("id in (:id_in)", Predicates.in(Predicates.bind("id", List.of(1, 2))));
  }

  @Test
  void combinesWithOr() {
    assertStatementEquals(
        "((id = :id) or (name != :name_neq))",
        Predicates.or(
            Predicates.eq(Predicates.bind("id", ":id")),
            Predicates.neq(Predicates.bind("name", ":name"))));
  }

  @Test
  void aliasesAColumn() {
    assertStatementEquals(
        "select name as first_name from users",
        Ddql.select(s -> s.from("users"), Predicates.as("name", "first_name")));
  }
}
