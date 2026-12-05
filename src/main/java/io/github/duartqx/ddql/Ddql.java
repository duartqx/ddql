package io.github.duartqx.ddql;

import io.github.duartqx.ddql.expr.Expr;
import io.github.duartqx.ddql.interfaces.Statement;
import io.github.duartqx.ddql.sql.FrameBound;
import io.github.duartqx.ddql.sql.NamedWindow;
import io.github.duartqx.ddql.sql.Over;
import io.github.duartqx.ddql.sql.Select;
import io.github.duartqx.ddql.sql.WindowKt;
import io.github.duartqx.ddql.sql.dml.Delete;
import io.github.duartqx.ddql.sql.dml.Insert;
import io.github.duartqx.ddql.sql.dml.Update;
import java.util.function.Consumer;
import java.util.function.Supplier;
import kotlin.Unit;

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

  public static Select orderBy(Select select, Consumer<Order> block) {
    return select.orderBy(
        orderBy -> {
          block.accept(new OrderImpl(orderBy));
          return Unit.INSTANCE;
        });
  }

  public static Insert onConflict(Insert insert, Consumer<OnConflict> block, Object... columns) {
    if (columns.length == 0) {
      return insert.onConflict(
          conflict -> {
            block.accept(new OnConflictImpl(conflict));
            return Unit.INSTANCE;
          });
    }

    return insert.onConflict(
        columns,
        conflict -> {
          block.accept(new OnConflictImpl(conflict));
          return Unit.INSTANCE;
        });
  }

  public static Window window(Consumer<Window> block) {
    return new WindowImpl(
        WindowKt.window(
            window -> {
              block.accept(new WindowImpl(window));
              return Unit.INSTANCE;
            }));
  }

  public static Select window(Select select, String name, Consumer<Window> block) {
    return select.window(
        name,
        window -> {
          block.accept(new WindowImpl(window));
          return Unit.INSTANCE;
        });
  }

  public static Expr over(Object expression, Window window) {
    return Over.INSTANCE.over(expr(expression), delegate(window));
  }

  public static Expr over(Object expression, Consumer<Window> block) {
    return over(expression, window(block));
  }

  public static Expr over(Object expression, String name, Consumer<Window> block) {
    NamedWindow window =
        WindowKt.window(
            name,
            specification -> {
              block.accept(new WindowImpl(specification));
              return Unit.INSTANCE;
            });

    return Over.INSTANCE.over(expr(expression), window);
  }

  public static FrameBound unboundedPreceding() {
    return WindowKt.unboundedPreceding();
  }

  public static FrameBound unboundedFollowing() {
    return WindowKt.unboundedFollowing();
  }

  public static FrameBound currentRow() {
    return WindowKt.currentRow();
  }

  public static FrameBound preceding(Object offset) {
    return WindowKt.preceding(offset);
  }

  public static FrameBound following(Object offset) {
    return WindowKt.following(offset);
  }

  private static io.github.duartqx.ddql.sql.Window delegate(Window window) {
    return ((WindowImpl) window).delegate;
  }

  private static Expr expr(Object value) {
    return new Expr(value);
  }

  private static <T> T configure(T builder, Consumer<T> block) {
    block.accept(builder);
    return builder;
  }
}
