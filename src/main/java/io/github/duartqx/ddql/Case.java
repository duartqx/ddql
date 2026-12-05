package io.github.duartqx.ddql;

public final class Case implements Statement {
  private final io.github.duartqx.ddql.sql.Case delegate = new io.github.duartqx.ddql.sql.Case();

  public Case whenThen(Object condition, Object value) {
    delegate.when(condition).then(value);
    return this;
  }

  public Case otherwise(Object value) {
    delegate.otherwise(value);
    return this;
  }

  @Override
  public String toStatementString() {
    return delegate.toStatementString();
  }

  @Override
  public String toString() {
    return toStatementString();
  }
}
