package io.github.duartqx.ddql.fixtures

import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

private const val THREADS = 16

/** Runs the block on 16 threads that start together, and rethrows the first failure. */
fun concurrently(block: (thread: Int) -> Unit) {
  val start = CyclicBarrier(THREADS)

  Executors.newFixedThreadPool(THREADS).use { pool ->
    pool
        .invokeAll(
            List(THREADS) { thread ->
              Callable {
                start.await()
                block(thread)
              }
            }
        )
        .forEach { it.get() }
  }
}
