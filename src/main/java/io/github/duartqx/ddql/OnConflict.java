package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Do;
import java.util.function.Consumer;
import kotlin.Unit;

public final class OnConflict {
  private final Insert insert;
  private final Object[] columns;
  private Object constraint;
  private Object expression;

  OnConflict(Insert insert, Object[] columns) {
    this.insert = insert;
    this.columns = columns.clone();
  }

  public OnConflict onConstraint(Object name) {
    this.constraint = name;
    return this;
  }

  public OnConflict where(Object expression) {
    this.expression = expression;
    return this;
  }

  public Insert doNothing() {
    return insert.applyConflict(
        columns,
        conflict -> {
          applyTo(conflict);
          conflict.doNothing();
        });
  }

  public Insert doUpdate(Consumer<Update> block) {
    return insert.applyConflict(
        columns,
        conflict -> {
          applyTo(conflict);
          conflict.doUpdate(
              update -> {
                block.accept(new UpdateImpl(update));
                return Unit.INSTANCE;
              });
        });
  }

  public Insert doSelect(Consumer<Select> block) {
    return insert.applyConflict(
        columns,
        conflict -> {
          applyTo(conflict);
          conflict.doSelect(
              select -> {
                block.accept(new SelectImpl(select));
                return Unit.INSTANCE;
              });
        });
  }

  private void applyTo(io.github.duartqx.ddql.sql.OnConflict conflict) {
    if (constraint != null) {
      conflict.onConstraint(constraint);
    }

    if (expression != null) {
      conflict.where(expression);
    }
  }

  public interface Update {

    Update set(Object column, Object value);

    String excluded(Object column);

    Update where(Object expression);
  }

  public interface Select {

    Select forUpdate();

    Select forNoKeyUpdate();

    Select forShare();

    Select forKeyShare();

    Select where(Object expression);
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
