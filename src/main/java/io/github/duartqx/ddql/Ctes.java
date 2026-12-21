package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.As;
import io.github.duartqx.ddql.sql.Cte;
import io.github.duartqx.ddql.sql.Expr;
import io.github.duartqx.ddql.sql.RecursiveCte;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Ctes {
  private Ctes() {}

  public static Cte with(
      Map<String, ? extends Statement> ctes, Supplier<? extends Statement> statement) {
    return new Cte(statements(ctes), statement.get());
  }

  public static Cte withRecursive(
      Map<String, ? extends Statement> ctes, Supplier<? extends Statement> statement) {
    return new RecursiveCte(statements(ctes), statement.get());
  }

  private static List<Expr> statements(Map<String, ? extends Statement> ctes) {
    List<Expr> statements = new ArrayList<>();

    for (Map.Entry<String, ? extends Statement> entry : ctes.entrySet()) {
      statements.add(As.INSTANCE.as(entry.getKey(), entry.getValue()));
    }

    return statements;
  }
}
