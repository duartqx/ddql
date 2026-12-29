package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import kotlin.test.Test
import kotlin.test.assertFailsWith

class WindowTest {
  @Test
  fun `window renders a valid frame`() {
    mapOf(
            "rows between 1 preceding and 1 preceding" to
                window { rows { between(preceding(1)) and preceding(1) } },
            "rows between current row and unbounded following" to
                window { rows { between(currentRow()) and unboundedFollowing() } },
            "rows current row" to window { rows { bound(currentRow()) } },
            "range unbounded preceding" to window { range { bound(unboundedPreceding()) } },
            "order by id asc groups 1 preceding" to
                window { groups { bound(preceding(1)) }.orderBy { asc("id") } },
            "order by id asc range between 1 preceding and 1 following" to
                window { orderBy { asc("id") }.range { between(preceding(1)) and following(1) } },
        )
        .forEach { (sql, window) -> assertStatementEquals(sql, window) }
  }

  @Test
  fun `frame rejects bounds that are out of order`() {
    listOf<Frame.() -> Unit>(
            { bound(following(1)) },
            { between(currentRow()) and preceding(1) },
            { between(following(1)) and currentRow() },
            { between(unboundedFollowing()) and unboundedFollowing() },
            { between(unboundedPreceding()) and unboundedPreceding() },
        )
        .forEach { frame -> assertFailsWith<IllegalStateException> { window { rows(frame) } } }
  }

  @Test
  fun `window rejects a frame without the order by it requires`() {
    listOf(
            window { groups { bound(unboundedPreceding()) } },
            window { range { bound(preceding(1)) } },
            window { range { between(currentRow()) and following(1) } },
            window { orderBy { asc("id") asc "total" }.range { bound(preceding(1)) } },
        )
        .forEach { assertFailsWith<IllegalStateException> { it.toStatementString() } }
  }
}
