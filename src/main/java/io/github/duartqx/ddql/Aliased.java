package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Expr;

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
    String rendered = new Expr(target).toStatementString();
    String source = target instanceof Statement ? "(" + rendered + ")" : rendered;

    return source + " as " + new Expr(alias).toStatementString();
  }
}
