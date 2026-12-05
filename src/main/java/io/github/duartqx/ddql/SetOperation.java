package io.github.duartqx.ddql;

import java.util.function.Consumer;
import kotlin.Unit;

public final class SetOperation implements Statement {
  private final io.github.duartqx.ddql.sql.SetOperation delegate;

  SetOperation(io.github.duartqx.ddql.sql.SetOperation delegate) {
    this.delegate = delegate;
  }

  public SetOperation orderBy(Consumer<Order> block) {
    delegate.orderBy(
        orderBy -> {
          block.accept(new OrderImpl(orderBy));
          return Unit.INSTANCE;
        });
    return this;
  }

  public SetOperation limit(Object count) {
    delegate.limit(count);
    return this;
  }

  public SetOperation offset(Object count) {
    delegate.offset(count);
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
