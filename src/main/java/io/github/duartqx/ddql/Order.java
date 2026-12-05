package io.github.duartqx.ddql;

public sealed interface Order permits OrderImpl {

  Order asc(Object target);

  Order desc(Object target);

  Order using(Object target, Object operator);

  Order nulls(Nulls placement);
}
