package io.github.duartqx.ddql;

import io.github.duartqx.ddql.interfaces.Statement;
import io.github.duartqx.ddql.sql.Select;
import io.github.duartqx.ddql.sql.dml.Delete;
import io.github.duartqx.ddql.sql.dml.Insert;
import io.github.duartqx.ddql.sql.dml.Update;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Ddql {
  private Ddql() {}

  public static String stmt(Supplier<? extends Statement> block) {
    return block.get().toStatementString();
  }

  public static Select select() {
    return new Select();
  }

  public static Select select(Object... columns) {
    return new Select(columns);
  }

  public static Select select(Consumer<Select> block) {
    return configure(new Select(), block);
  }

  public static Select select(Consumer<Select> block, Object... columns) {
    return configure(new Select(columns), block);
  }

  public static Insert insert(Consumer<Insert> block) {
    return configure(new Insert(), block);
  }

  public static Update update(Object target, Consumer<Update> block) {
    return configure(new Update(target), block);
  }

  public static Delete delete(Object target, Consumer<Delete> block) {
    return configure(new Delete(target), block);
  }

  private static <T> T configure(T builder, Consumer<T> block) {
    block.accept(builder);
    return builder;
  }
}
