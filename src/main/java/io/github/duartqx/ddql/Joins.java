package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.CrossJoin;
import io.github.duartqx.ddql.sql.Join;
import io.github.duartqx.ddql.sql.JoinKt;

public final class Joins {
  private Joins() {}

  public static Join inner(Object target) {
    return JoinKt.inner(target);
  }

  public static Join left(Object target) {
    return JoinKt.left(target);
  }

  public static Join right(Object target) {
    return JoinKt.right(target);
  }

  public static Join full(Object target) {
    return JoinKt.full(target);
  }

  public static CrossJoin cross(Object target) {
    return JoinKt.cross(target);
  }

  public static JoinStatement natural(Object target) {
    return JoinKt.natural(target);
  }

  public static Join leftLateral(Object target) {
    return JoinKt.leftLateral(target);
  }

  public static Join innerLateral(Object target) {
    return JoinKt.innerLateral(target);
  }

  public static CrossJoin crossLateral(Object target) {
    return JoinKt.crossLateral(target);
  }
}
