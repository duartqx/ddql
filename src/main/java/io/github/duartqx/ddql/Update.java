package io.github.duartqx.ddql;

public final class Update implements Statement {
  private final io.github.duartqx.ddql.sql.Update delegate;

  Update(Object target) {
    this.delegate = new io.github.duartqx.ddql.sql.Update(target);
  }

  public Update set(Object column, Object value) {
    delegate.set(column, value);
    return this;
  }

  public Update set(Object column) {
    delegate.set(column);
    return this;
  }

  public Update from(Object... sources) {
    delegate.from(sources);
    return this;
  }

  public Update where(Object expression) {
    delegate.where(expression);
    return this;
  }

  public Update returning(Object... columns) {
    delegate.returning(columns);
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
