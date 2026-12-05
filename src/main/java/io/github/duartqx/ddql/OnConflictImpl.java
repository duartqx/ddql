package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.dml.Do;
import java.util.function.Consumer;
import kotlin.Unit;

final class OnConflictImpl implements io.github.duartqx.ddql.OnConflict {
  private final io.github.duartqx.ddql.sql.dml.OnConflict delegate;

  OnConflictImpl(io.github.duartqx.ddql.sql.dml.OnConflict delegate) {
    this.delegate = delegate;
  }

  @Override
  public io.github.duartqx.ddql.OnConflict onConstraint(Object name) {
    delegate.onConstraint(name);
    return this;
  }

  @Override
  public io.github.duartqx.ddql.OnConflict where(Object expression) {
    delegate.where(expression);
    return this;
  }

  @Override
  public void doNothing() {
    delegate.doNothing();
  }

  @Override
  public void doUpdate(Consumer<Update> block) {
    delegate.doUpdate(
        update -> {
          block.accept(new UpdateImpl(update));
          return Unit.INSTANCE;
        });
  }

  @Override
  public void doSelect(Consumer<Select> block) {
    delegate.doSelect(
        select -> {
          block.accept(new SelectImpl(select));
          return Unit.INSTANCE;
        });
  }

  private static final class UpdateImpl implements Update {
    private final Do.Update delegate;

    UpdateImpl(Do.Update delegate) {
      this.delegate = delegate;
    }

    @Override
    public Update set(Object column, Object value) {
      delegate.set(column, value);
      return this;
    }

    @Override
    public String excluded(Object column) {
      return delegate.excluded(column);
    }

    @Override
    public Update where(Object expression) {
      delegate.where(expression);
      return this;
    }
  }

  private static final class SelectImpl implements Select {
    private final Do.Select delegate;

    SelectImpl(Do.Select delegate) {
      this.delegate = delegate;
    }

    @Override
    public Select forUpdate() {
      delegate.forUpdate();
      return this;
    }

    @Override
    public Select forNoKeyUpdate() {
      delegate.forNoKeyUpdate();
      return this;
    }

    @Override
    public Select forShare() {
      delegate.forShare();
      return this;
    }

    @Override
    public Select forKeyShare() {
      delegate.forKeyShare();
      return this;
    }

    @Override
    public Select where(Object expression) {
      delegate.where(expression);
      return this;
    }
  }
}
