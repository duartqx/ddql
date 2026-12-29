package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Distinct;
import io.github.duartqx.ddql.sql.Exists;
import io.github.duartqx.ddql.sql.ExistsKt;
import io.github.duartqx.ddql.sql.Expr;
import io.github.duartqx.ddql.sql.FrameBound;
import io.github.duartqx.ddql.sql.GroupingExpression;
import io.github.duartqx.ddql.sql.Lateral;
import io.github.duartqx.ddql.sql.NamedWindow;
import io.github.duartqx.ddql.sql.Over;
import io.github.duartqx.ddql.sql.QueryKt;
import io.github.duartqx.ddql.sql.SelectKt;
import io.github.duartqx.ddql.sql.Table;
import io.github.duartqx.ddql.sql.WindowKt;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Supplier;
import kotlin.Unit;

public final class Ddql {
  private Ddql() {}

  public static String stmt(Supplier<? extends Statement> block) {
    return block.get().toStatementString();
  }

  public static Select select() {
    return new Select(new io.github.duartqx.ddql.sql.Select());
  }

  public static Select select(Object... columns) {
    return new Select(new io.github.duartqx.ddql.sql.Select(columns));
  }

  public static Select select(Consumer<Select> block) {
    return configure(select(), block);
  }

  public static Select select(Consumer<Select> block, Object... columns) {
    return configure(select(columns), block);
  }

  /** Returns a new query that adds the condition to a query from Select.toQuery. */
  public static Statement where(Statement query, Object condition) {
    return QueryKt.where(query, condition);
  }

  public static Insert insert() {
    return new Insert();
  }

  public static Insert insert(Consumer<Insert> block) {
    return configure(new Insert(), block);
  }

  public static Update update(Object target) {
    return new Update(target);
  }

  public static Update update(Object target, Consumer<Update> block) {
    return configure(new Update(target), block);
  }

  public static Delete delete(Object target) {
    return new Delete(target);
  }

  public static Delete delete(Object target, Consumer<Delete> block) {
    return configure(new Delete(target), block);
  }

  public static Window window(Consumer<Window> block) {
    return new WindowImpl(
        WindowKt.window(
            window -> {
              block.accept(new WindowImpl(window));
              return Unit.INSTANCE;
            }));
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

  public static Table table(Object target) {
    return SelectKt.table(target);
  }

  public static Lateral lateral(Object target) {
    return SelectKt.lateral(target);
  }

  public static Distinct distinct(Object expression) {
    return SelectKt.distinct(expression);
  }

  public static GroupingExpression rollup(Object... expressions) {
    return SelectKt.rollup(expressions);
  }

  public static GroupingExpression cube(Object... expressions) {
    return SelectKt.cube(expressions);
  }

  public static GroupingExpression groupingSets(Collection<?>... sets) {
    return SelectKt.groupingSets(sets);
  }

  public static Exists exists(Statement statement) {
    return ExistsKt.exists(statement);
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
