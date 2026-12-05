package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Lock;
import io.github.duartqx.ddql.sql.SelectKt;

public final class Locks {
  private Locks() {}

  public static Lock forUpdate() {
    return SelectKt.forUpdate();
  }

  public static Lock forNoKeyUpdate() {
    return SelectKt.forNoKeyUpdate();
  }

  public static Lock forShare() {
    return SelectKt.forShare();
  }

  public static Lock forKeyShare() {
    return SelectKt.forKeyShare();
  }
}
