package io.github.duartqx.ddql;

import io.github.duartqx.ddql.sql.AtTimeZone;
import io.github.duartqx.ddql.sql.Between;
import io.github.duartqx.ddql.sql.Bound;
import io.github.duartqx.ddql.sql.BoundKt;
import io.github.duartqx.ddql.sql.Cast;
import io.github.duartqx.ddql.sql.Collate;
import io.github.duartqx.ddql.sql.Distinct;
import io.github.duartqx.ddql.sql.Eq;
import io.github.duartqx.ddql.sql.Expr;
import io.github.duartqx.ddql.sql.ExprKt;
import io.github.duartqx.ddql.sql.Gt;
import io.github.duartqx.ddql.sql.Gte;
import io.github.duartqx.ddql.sql.In;
import io.github.duartqx.ddql.sql.Like;
import io.github.duartqx.ddql.sql.Lt;
import io.github.duartqx.ddql.sql.Lte;
import io.github.duartqx.ddql.sql.Neq;
import io.github.duartqx.ddql.sql.Null;
import io.github.duartqx.ddql.sql.Quantifier;
import io.github.duartqx.ddql.sql.Where;
import io.github.duartqx.ddql.sql.WhereKt;

public final class Predicates {
  private Predicates() {}

  public static Aliased as(Object column, Object alias) {
    return new Aliased(column, alias);
  }

  public static Expr eq(Object column, Object value) {
    return Eq.INSTANCE.eq(sql(column), value);
  }

  public static Expr eq(Object param) {
    return Eq.INSTANCE.eq(param);
  }

  public static Where eq(Bound bound) {
    return BoundKt.eq(bound);
  }

  public static Expr neq(Object column, Object value) {
    return Neq.INSTANCE.neq(sql(column), value);
  }

  public static Expr neq(Object param) {
    return Neq.INSTANCE.neq(param);
  }

  public static Where neq(Bound bound) {
    return BoundKt.neq(bound);
  }

  public static Expr gt(Object column, Object value) {
    return Gt.INSTANCE.gt(sql(column), value);
  }

  public static Expr gt(Object param) {
    return Gt.INSTANCE.gt(param);
  }

  public static Where gt(Bound bound) {
    return BoundKt.gt(bound);
  }

  public static Expr lt(Object column, Object value) {
    return Lt.INSTANCE.lt(sql(column), value);
  }

  public static Expr lt(Object param) {
    return Lt.INSTANCE.lt(param);
  }

  public static Where lt(Bound bound) {
    return BoundKt.lt(bound);
  }

  public static Expr gte(Object column, Object value) {
    return Gte.INSTANCE.gte(sql(column), value);
  }

  public static Expr gte(Object param) {
    return Gte.INSTANCE.gte(param);
  }

  public static Where gte(Bound bound) {
    return BoundKt.gte(bound);
  }

  public static Expr lte(Object column, Object value) {
    return Lte.INSTANCE.lte(sql(column), value);
  }

  public static Expr lte(Object param) {
    return Lte.INSTANCE.lte(param);
  }

  public static Where lte(Bound bound) {
    return BoundKt.lte(bound);
  }

  public static Expr isNull(Object column) {
    return Null.INSTANCE.isNull(sql(column));
  }

  public static Expr isNotNull(Object column) {
    return Null.INSTANCE.isNotNull(sql(column));
  }

  public static Expr in(Object column, Object values) {
    return In.INSTANCE.in(sql(column), values);
  }

  public static Expr in(Object param) {
    return In.INSTANCE.in(param);
  }

  public static Where in(Bound bound) {
    return BoundKt.in(bound);
  }

  public static Expr between(Object column, Object low, Object high) {
    return Between.INSTANCE.between(sql(column), low, high);
  }

  public static Expr like(Object column, Object pattern) {
    return Like.INSTANCE.like(sql(column), pattern);
  }

  public static Expr ilike(Object column, Object pattern) {
    return Like.INSTANCE.ilike(sql(column), pattern);
  }

  public static Expr cast(Object column, Object type) {
    return Cast.INSTANCE.cast(sql(column), type);
  }

  public static Expr atTimeZone(Object column, Object zone) {
    return AtTimeZone.INSTANCE.atTimeZone(sql(column), zone);
  }

  public static Expr collate(Object column, Object collation) {
    return Collate.INSTANCE.collate(sql(column), collation);
  }

  public static Expr isDistinctFrom(Object column, Object other) {
    return Distinct.Companion.isDistinctFrom(sql(column), other);
  }

  public static Expr isDistinctFrom(Object param) {
    return Distinct.Companion.isDistinctFrom(param);
  }

  public static Expr isNotDistinctFrom(Object column, Object other) {
    return Distinct.Companion.isNotDistinctFrom(sql(column), other);
  }

  public static Expr isNotDistinctFrom(Object param) {
    return Distinct.Companion.isNotDistinctFrom(param);
  }

  public static Quantifier any(Object target) {
    return ExprKt.any(target);
  }

  public static Quantifier all(Object target) {
    return ExprKt.all(target);
  }

  public static Quantifier some(Object target) {
    return ExprKt.some(target);
  }

  public static boolean isIdentifier(String name) {
    return ExprKt.isIdentifier(name);
  }

  public static Bound bind(Object column, Object value) {
    return BoundKt.bind(sql(column), value);
  }

  public static Bound bind(Object column, String param, Object value) {
    return BoundKt.bind(sql(column), param, value);
  }

  public static Where or(Where left, Where right) {
    return WhereKt.or(left, right);
  }

  private static String sql(Object value) {
    return new Expr(value).toStatementString();
  }
}
