package io.github.duartqx.ddql.expr

/** Applies a SQL FILTER clause to an aggregate expression. */
public object Filter {
  private fun filtered(aggregate: Any, condition: Any): Expr =
      Expr("${Expr(aggregate)} filter (where ${Expr(condition)})")

  public infix fun String.filter(condition: Any): Expr = filtered(this, condition)

  public infix fun Expr.filter(condition: Any): Expr = filtered(this, condition)
}
