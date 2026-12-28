package io.github.andrianleah.lanternfish.core.report

import kotlin.coroutines.cancellation.CancellationException

/** What [block] gives, or null when it fails; a cancellation still cancels. What looks for a crash must not be one. */
internal inline fun <T> quietly(block: () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
