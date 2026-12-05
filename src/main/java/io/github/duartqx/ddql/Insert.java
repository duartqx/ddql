package io.github.duartqx.ddql;

import java.util.function.Consumer;
import java.util.function.Supplier;
import kotlin.Unit;

public final class Insert implements Statement {
  private final io.github.duartqx.ddql.sql.Insert delegate =
      new io.github.duartqx.ddql.sql.Insert();

  public Insert into(Object destination) {
    delegate.into(destination);
    return this;
  }

  public Insert columns(Object... columns) {
    delegate.columns(columns);
    return this;
  }

  public Insert values(Object... values) {
    delegate.values(values);
    return this;
  }

  public Insert defaultValues() {
    delegate.defaultValues();
    return this;
  }

  public Insert overridingSystemValue() {
    delegate.overridingSystemValue();
    return this;
  }

  public Insert overridingUserValue() {
    delegate.overridingUserValue();
    return this;
  }

  public Insert from(Supplier<? extends Statement> block) {
    delegate.from(
        () -> {
          return block.get();
        });
    return this;
  }

  public OnConflict onConflict(Object... columns) {
    return new OnConflict(this, columns);
  }

  public Insert returning(Object... columns) {
    delegate.returning(columns);
    return this;
  }

  Insert applyConflict(Object[] columns, Consumer<io.github.duartqx.ddql.sql.OnConflict> block) {
    if (columns.length == 0) {
      delegate.onConflict(
          conflict -> {
            block.accept(conflict);
            return Unit.INSTANCE;
          });
    } else {
      delegate.onConflict(
          columns,
          conflict -> {
            block.accept(conflict);
            return Unit.INSTANCE;
          });
    }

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
