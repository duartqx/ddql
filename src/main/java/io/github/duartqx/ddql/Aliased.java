package io.github.duartqx.ddql;

import io.github.duartqx.ddql.expr.Expr;
import io.github.duartqx.ddql.interfaces.Statement;
import kotlin.Pair;

public final class Aliased implements Statement {
  private final Object target;
  private final Object alias;

  public Aliased(Object target, Object alias) {
    this.target = target;
    this.alias = alias;
  }

  @Override
  public String toStatementString() {
    return new Expr(new Pair<>(target, alias)).toStatementString();
  }

  @Override
  public String toString() {
    return toStatementString();
  }
}
