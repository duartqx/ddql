package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Cte;
import io.github.duartqx.ddql.sql.CteKt;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import kotlin.Pair;

public final class Ctes {
  private Ctes() {}

  public static Cte with(
      Map<String, ? extends Statement> ctes, Supplier<? extends Statement> statement) {
    return CteKt.with(pairs(ctes), statement::get);
  }

  public static Cte withRecursive(
      Map<String, ? extends Statement> ctes, Supplier<? extends Statement> statement) {
    return CteKt.withRecursive(pairs(ctes), statement::get);
  }

  private static Pair<Object, Statement>[] pairs(Map<String, ? extends Statement> ctes) {
    List<Pair<Object, Statement>> pairs = new ArrayList<>();

    for (Map.Entry<String, ? extends Statement> entry : ctes.entrySet()) {
      pairs.add(new Pair<>(entry.getKey(), entry.getValue()));
    }

    @SuppressWarnings("unchecked")
    Pair<Object, Statement>[] array = pairs.toArray(new Pair[0]);
    return array;
  }
}
