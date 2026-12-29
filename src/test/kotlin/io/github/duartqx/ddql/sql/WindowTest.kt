package io.github.duartqx.ddql.sql

import io.github.duartqx.ddql.fixtures.assertStatementEquals
import io.github.duartqx.ddql.select
import kotlin.test.Test
import kotlin.test.assertFailsWith

class WindowTest {
  @Test
  fun `frame renders every valid bound`() {
    assertStatementEquals(
        "rows between 1 preceding and 1 preceding",
        window { rows { between(preceding(1)) and preceding(1) } },
    )
    assertStatementEquals(
        "rows between current row and unbounded following",
        window { rows { between(currentRow()) and unboundedFollowing() } },
    )
    assertStatementEquals("rows 1 preceding", window { rows { bound(preceding(1)) } })
    assertStatementEquals("rows current row", window { rows { bound(currentRow()) } })
    assertStatementEquals(
        "range unbounded preceding",
        window { range { bound(unboundedPreceding()) } },
    )
  }

  @Test
  fun `frame rejects a start after its end`() {
    assertFailsWith<IllegalStateException> { window { rows { bound(following(1)) } } }
    assertFailsWith<IllegalStateException> {
      window { rows { between(currentRow()) and preceding(1) } }
    }
    assertFailsWith<IllegalStateException> {
      window { rows { between(following(1)) and currentRow() } }
    }
  }

  @Test
  fun `frame rejects an unbounded end on the wrong side`() {
    assertFailsWith<IllegalStateException> {
      window { rows { between(unboundedFollowing()) and unboundedFollowing() } }
    }
    assertFailsWith<IllegalStateException> {
      window { rows { between(unboundedPreceding()) and unboundedPreceding() } }
    }
  }

  @Test
  fun `groups frame requires order by`() {
    assertFailsWith<IllegalStateException> {
      window { groups { bound(unboundedPreceding()) } }.toStatementString()
    }
    assertStatementEquals(
        "order by id asc groups unbounded preceding",
        window {
          groups { bound(unboundedPreceding()) }
          orderBy { asc("id") }
        },
    )
  }

  @Test
  fun `range frame with an offset requires one order by expression`() {
    assertFailsWith<IllegalStateException> {
      window { range { bound(preceding(1)) } }.toStatementString()
    }
    assertFailsWith<IllegalStateException> {
      window {
        orderBy { asc("id") asc "total" }
        range { bound(preceding(1)) }
      }
          .toStatementString()
    }
    assertStatementEquals(
        "order by id asc range between 1 preceding and 1 following",
        window {
          orderBy { asc("id") }
          range { between(preceding(1)) and following(1) }
        },
    )
  }

  @Test
  fun `select rejects two windows with the same name`() {
    assertFailsWith<IllegalStateException> {
      select {
        from("users")
        window("w") { orderBy { asc("id") } }
        window("w") { orderBy { asc("total") } }
      }
          .toStatementString()
    }
  }
}
