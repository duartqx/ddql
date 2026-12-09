package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.Expr;
import io.github.duartqx.ddql.sql.FunctionsKt;

public final class Functions {
  private Functions() {}

  public static Expr count(Object... expressions) {
    return FunctionsKt.count(expressions);
  }

  public static Expr sum(Object expression) {
    return FunctionsKt.sum(expression);
  }

  public static Expr avg(Object expression) {
    return FunctionsKt.avg(expression);
  }

  public static Expr min(Object expression) {
    return FunctionsKt.min(expression);
  }

  public static Expr max(Object expression) {
    return FunctionsKt.max(expression);
  }

  public static Expr rowNumber() {
    return FunctionsKt.rowNumber();
  }

  public static Expr rank() {
    return FunctionsKt.rank();
  }

  public static Expr denseRank() {
    return FunctionsKt.denseRank();
  }

  public static Expr percentRank() {
    return FunctionsKt.percentRank();
  }

  public static Expr cumeDist() {
    return FunctionsKt.cumeDist();
  }

  public static Expr ntile(Object buckets) {
    return FunctionsKt.ntile(buckets);
  }

  public static Expr lag(Object expression) {
    return FunctionsKt.lag(expression, null, null);
  }

  public static Expr lag(Object expression, Object offset) {
    return FunctionsKt.lag(expression, offset, null);
  }

  public static Expr lag(Object expression, Object offset, Object defaultValue) {
    return FunctionsKt.lag(expression, offset, defaultValue);
  }

  public static Expr lead(Object expression) {
    return FunctionsKt.lead(expression, null, null);
  }

  public static Expr lead(Object expression, Object offset) {
    return FunctionsKt.lead(expression, offset, null);
  }

  public static Expr lead(Object expression, Object offset, Object defaultValue) {
    return FunctionsKt.lead(expression, offset, defaultValue);
  }

  public static Expr firstValue(Object expression) {
    return FunctionsKt.firstValue(expression);
  }

  public static Expr lastValue(Object expression) {
    return FunctionsKt.lastValue(expression);
  }

  public static Expr nthValue(Object expression, Object n) {
    return FunctionsKt.nthValue(expression, n);
  }

  public static Expr scalar(Statement statement) {
    return FunctionsKt.scalar(statement);
  }

  public static Expr coalesce(Object... expressions) {
    return FunctionsKt.coalesce(expressions);
  }

  public static Expr currentTimestamp() {
    return FunctionsKt.currentTimestamp();
  }
}
