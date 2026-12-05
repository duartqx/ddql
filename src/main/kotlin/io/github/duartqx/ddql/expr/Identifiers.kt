package io.github.duartqx.ddql.expr

private val identifier = Regex("[A-Za-z_][A-Za-z0-9_]*")

/** Returns whether [name] is a SQL identifier. */
public fun isIdentifier(name: String): Boolean = identifier.matches(name)
