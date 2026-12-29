package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Fetch;
import io.github.duartqx.ddql.sql.Lock;
import io.github.duartqx.ddql.sql.NamedWindow;
import java.util.function.Consumer;
import kotlin.Unit;

public final class Select implements Statement {
  private final io.github.duartqx.ddql.sql.Select delegate;

  Select(io.github.duartqx.ddql.sql.Select delegate) {
    this.delegate = delegate;
  }

  public Select from(Object source) {
    delegate.from(source);
    return this;
  }

  public Select join(JoinStatement statement) {
    delegate.join(statement);
    return this;
  }

  public Select where(Object expression) {
    delegate.where(expression);
    return this;
  }

  public Select groupBy(Object... expressions) {
    delegate.groupBy(expressions);
    return this;
  }

  public Select having(Object expression) {
    delegate.having(expression);
    return this;
  }

  public Select orderBy(Consumer<Order> block) {
    delegate.orderBy(
        orderBy -> {
          block.accept(new OrderImpl(orderBy));
          return Unit.INSTANCE;
        });
    return this;
  }

  public Select limit(Object count) {
    delegate.limit(count);
    return this;
  }

  public Select offset(Object count) {
    delegate.offset(count);
    return this;
  }

  public Select fetch(Fetch statement) {
    delegate.fetch(statement);
    return this;
  }

  public Select lock(Lock statement) {
    delegate.lock(statement);
    return this;
  }

  public Select window(String name, Consumer<Window> block) {
    delegate.window(
        name,
        window -> {
          block.accept(new WindowImpl(window));
          return Unit.INSTANCE;
        });
    return this;
  }

  public Select window(NamedWindow statement) {
    delegate.window(statement);
    return this;
  }

  public SetOperation union(Statement statement) {
    return new SetOperation(io.github.duartqx.ddql.sql.SelectKt.union(delegate, branch(statement)));
  }

  public SetOperation unionAll(Statement statement) {
    return new SetOperation(
        io.github.duartqx.ddql.sql.SelectKt.unionAll(delegate, branch(statement)));
  }

  public SetOperation intersect(Statement statement) {
    return new SetOperation(
        io.github.duartqx.ddql.sql.SelectKt.intersect(delegate, branch(statement)));
  }

  public SetOperation intersectAll(Statement statement) {
    return new SetOperation(
        io.github.duartqx.ddql.sql.SelectKt.intersectAll(delegate, branch(statement)));
  }

  public SetOperation except(Statement statement) {
    return new SetOperation(
        io.github.duartqx.ddql.sql.SelectKt.except(delegate, branch(statement)));
  }

  public SetOperation exceptAll(Statement statement) {
    return new SetOperation(
        io.github.duartqx.ddql.sql.SelectKt.exceptAll(delegate, branch(statement)));
  }

  private static Statement branch(Statement statement) {
    return statement instanceof Select select ? select.delegate : statement;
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
