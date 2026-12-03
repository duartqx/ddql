package io.github.duartqx.ddql.expr

/** Provides SQL type casts. */
public object Cast {
  private fun cast(target: Any, type: Any): Expr = Expr("${Expr(target)}::${Expr(type)}")

  /** Casts this column to the given SQL type. */
  public fun String.cast(type: Any): Expr = cast(this, type)

  /** Casts this expression to the given SQL type. */
  public fun Expr.cast(type: Any): Expr = cast(this, type)
}

/** Provides the SQL AT TIME ZONE conversion. */
public object AtTimeZone {
  private fun atTimeZone(target: Any, zone: Any): Expr =
      Expr("${Expr(target)} at time zone ${Expr(zone)}")

  /** Converts this column to the given time zone. */
  public infix fun String.atTimeZone(zone: Any): Expr = atTimeZone(this, zone)

  /** Converts this expression to the given time zone. */
  public infix fun Expr.atTimeZone(zone: Any): Expr = atTimeZone(this, zone)
}

/** Provides SQL COLLATE expressions. */
public object Collate {
  private fun collate(target: Any, collation: Any): Expr =
      Expr("${Expr(target)} collate ${Expr(collation)}")

  /** Applies the given collation to this column. */
  public infix fun String.collate(collation: Any): Expr = collate(this, collation)

  /** Applies the given collation to this expression. */
  public infix fun Expr.collate(collation: Any): Expr = collate(this, collation)
}
