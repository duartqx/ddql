package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.FrameBound;
import java.util.function.Consumer;

public sealed interface Window permits WindowImpl {

  Window partitionBy(Object... expressions);

  Window orderBy(Consumer<Order> block);

  Window rows(Consumer<Frame> block);

  Window range(Consumer<Frame> block);

  Window groups(Consumer<Frame> block);

  interface Frame {

    Frame between(FrameBound bound);

    Frame and(FrameBound bound);

    Frame bound(FrameBound bound);
  }
}
