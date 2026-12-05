package io.github.duartqx.ddql;

public final class Delete implements Statement {
  private final io.github.duartqx.ddql.sql.Delete delegate;

  Delete(Object target) {
    this.delegate = new io.github.duartqx.ddql.sql.Delete(target);
  }

  public Delete using(Object... sources) {
    delegate.using(sources);
    return this;
  }

  public Delete where(Object expression) {
    delegate.where(expression);
    return this;
  }

  public Delete returning(Object... columns) {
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
