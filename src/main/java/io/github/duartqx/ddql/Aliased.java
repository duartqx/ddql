package io.github.duartqx.ddql;

import io.github.duartqx.ddql.expr.Expr;

public final class Aliased {
  private final Object target;
  private final Object alias;

  public Aliased(Object target, Object alias) {
    this.target = target;
    this.alias = alias;
  }

  public String toStatementString() {
    return toString();
  }

  @Override
  public String toString() {
    return new Expr(target).toStatementString() + " as " + new Expr(alias).toStatementString();
  }
}
