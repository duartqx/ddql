package io.github.duartqx.ddql;

import static io.github.duartqx.ddql.fixtures.StatementAssertions.assertStatementEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.duartqx.ddql.sql.Alias;
import io.github.duartqx.ddql.sql.Inner;
import io.github.duartqx.ddql.sql.Spec;
import io.github.duartqx.ddql.sql.Where;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ZooSpecQueryTest {

  private static final String CONDITION =
      "((((((((((((((k.badge_number = :badge_number) or (k.keeper_id = :keeper_id)))"
          + " and (f.created_at >= :start_date))) and (f.created_at <= :end_date)))"
          + " and (f.served_at >= :start_served_date))) and (f.served_at <= :end_served_date)))"
          + " and (f.batched_at >= :start_batch_date))) and (f.batched_at <= :end_batch_date))";

  @Test
  void buildsTheZooFeedingQuery() {
    Where condition =
        zooFeedings(
                Long.valueOf(7),
                "K-1",
                "2024-01-01",
                "2024-02-01",
                "2024-01-05",
                "2024-01-20",
                "2024-01-10",
                "2024-01-25")
            .toWhere();

    Alias pt = new Alias("pt");
    Alias f = new Alias("f");
    Alias k = new Alias("k");
    Alias e = new Alias("e");

    Select select =
        Ddql.select(
            s -> {
              s.from(Predicates.as("visits", pt));
              s.join(
                  new Inner(Predicates.as("feedings", f)).on(Predicates.eq("f.visit_id", "pt.id")));
              s.join(
                  new Inner(Predicates.as("keepers", k)).on(Predicates.eq("k.id", "f.keeper_id")));
              s.join(
                  new Inner(Predicates.as("enclosures", e))
                      .on(Predicates.eq("e.id", "pt.enclosure_id")));
              s.where(condition);
              s.orderBy(o -> o.desc("f.created_at"));
              s.limit(50).offset(100);
            },
            Predicates.as("f.feeding_id", "id"),
            Predicates.as("e.enclosure_id", "enclosureId"),
            Predicates.as("f.state", "status"));

    assertStatementEquals(
        "select f.feeding_id as id, e.enclosure_id as enclosureId, f.state as status "
            + "from visits as pt "
            + "join feedings as f on f.visit_id = pt.id "
            + "join keepers as k on k.id = f.keeper_id "
            + "join enclosures as e on e.id = pt.enclosure_id "
            + "where "
            + CONDITION
            + " order by f.created_at desc limit 50 offset 100",
        select);

    Map<String, Object> expected = new LinkedHashMap<>();
    expected.put("badge_number", Long.valueOf(7));
    expected.put("keeper_id", "K-1");
    expected.put("start_date", "2024-01-01");
    expected.put("end_date", "2024-02-01");
    expected.put("start_served_date", "2024-01-05");
    expected.put("end_served_date", "2024-01-20");
    expected.put("start_batch_date", "2024-01-10");
    expected.put("end_batch_date", "2024-01-25");

    assertEquals(expected, condition.getParams());
  }

  @Test
  void omitsTheConditionWhenNoFilterIsGiven() {
    assertNull(zooFeedings(null, null, null, null, null, null, null, null).toWhere());
  }

  private static Spec zooFeedings(
      Long badgeNumber,
      String keeperId,
      String startDate,
      String endDate,
      String startServedDate,
      String endServedDate,
      String startBatchDate,
      String endBatchDate) {
    return () -> {
      Alias k = new Alias("k");
      Alias f = new Alias("f");

      List<Where> conditions = new ArrayList<>();
      Where identity =
          Predicates.or(
              badgeNumber == null
                  ? null
                  : Predicates.eq(
                      Predicates.bind(k.get("badge_number"), "badge_number", badgeNumber)),
              keeperId == null
                  ? null
                  : Predicates.eq(Predicates.bind(k.get("keeper_id"), "keeper_id", keeperId)));

      if (identity != null) {
        conditions.add(identity);
      }
      if (startDate != null) {
        conditions.add(
            Predicates.gte(Predicates.bind(f.get("created_at"), "start_date", startDate)));
      }
      if (endDate != null) {
        conditions.add(Predicates.lte(Predicates.bind(f.get("created_at"), "end_date", endDate)));
      }
      if (startServedDate != null) {
        conditions.add(
            Predicates.gte(
                Predicates.bind(f.get("served_at"), "start_served_date", startServedDate)));
      }
      if (endServedDate != null) {
        conditions.add(
            Predicates.lte(Predicates.bind(f.get("served_at"), "end_served_date", endServedDate)));
      }
      if (startBatchDate != null) {
        conditions.add(
            Predicates.gte(
                Predicates.bind(f.get("batched_at"), "start_batch_date", startBatchDate)));
      }
      if (endBatchDate != null) {
        conditions.add(
            Predicates.lte(Predicates.bind(f.get("batched_at"), "end_batch_date", endBatchDate)));
      }

      if (conditions.isEmpty()) {
        return null;
      }

      Where combined = conditions.get(0);
      for (Where next : conditions.subList(1, conditions.size())) {
        combined = combined.and(next);
      }

      return combined;
    };
  }
}
