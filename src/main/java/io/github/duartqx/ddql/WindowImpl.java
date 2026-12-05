package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.FrameBound;
import java.util.function.Consumer;
import kotlin.Unit;

final class WindowImpl implements io.github.duartqx.ddql.Window {
  final io.github.duartqx.ddql.sql.Window delegate;

  WindowImpl(io.github.duartqx.ddql.sql.Window delegate) {
    this.delegate = delegate;
  }

  @Override
  public io.github.duartqx.ddql.Window partitionBy(Object... expressions) {
    delegate.partitionBy(expressions);
    return this;
  }

  @Override
  public io.github.duartqx.ddql.Window orderBy(Consumer<Order> block) {
    delegate.orderBy(
        orderBy -> {
          block.accept(new OrderImpl(orderBy));
          return Unit.INSTANCE;
        });
    return this;
  }

  @Override
  public io.github.duartqx.ddql.Window rows(Consumer<Frame> block) {
    delegate.rows(
        frame -> {
          block.accept(new FrameImpl(frame));
          return Unit.INSTANCE;
        });
    return this;
  }

  @Override
  public io.github.duartqx.ddql.Window range(Consumer<Frame> block) {
    delegate.range(
        frame -> {
          block.accept(new FrameImpl(frame));
          return Unit.INSTANCE;
        });
    return this;
  }

  @Override
  public io.github.duartqx.ddql.Window groups(Consumer<Frame> block) {
    delegate.groups(
        frame -> {
          block.accept(new FrameImpl(frame));
          return Unit.INSTANCE;
        });
    return this;
  }

  private static final class FrameImpl implements Frame {
    private final io.github.duartqx.ddql.sql.Frame delegate;

    FrameImpl(io.github.duartqx.ddql.sql.Frame delegate) {
      this.delegate = delegate;
    }

    @Override
    public Frame between(FrameBound bound) {
      delegate.between(bound);
      return this;
    }

    @Override
    public Frame and(FrameBound bound) {
      delegate.and(bound);
      return this;
    }

    @Override
    public Frame bound(FrameBound bound) {
      delegate.bound(bound);
      return this;
    }
  }
}
