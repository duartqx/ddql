package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Fetch;
import io.github.duartqx.ddql.sql.SelectKt;

public final class Fetches {
  private Fetches() {}

  public static Fetch first(Object count) {
    return SelectKt.first(count);
  }

  public static Fetch next(Object count) {
    return SelectKt.next(count);
  }
}
