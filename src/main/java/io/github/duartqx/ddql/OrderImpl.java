package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.NullPlacement;
import io.github.duartqx.ddql.sql.OrderBy;

final class OrderImpl implements Order {
  private final OrderBy delegate;

  OrderImpl(OrderBy delegate) {
    this.delegate = delegate;
  }

  @Override
  public Order asc(Object target) {
    delegate.asc(target);
    return this;
  }

  @Override
  public Order desc(Object target) {
    delegate.desc(target);
    return this;
  }

  @Override
  public Order using(Object target, Object operator) {
    delegate.using(target, operator);
    return this;
  }

  @Override
  public Order nulls(Nulls placement) {
    delegate.nulls(
        switch (placement) {
          case FIRST -> NullPlacement.First.INSTANCE;
          case LAST -> NullPlacement.Last.INSTANCE;
        });
    return this;
  }
}
