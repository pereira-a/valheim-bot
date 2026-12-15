package valheim.runtime

import valheim.council.ActionExecutor
import valheim.council.Reconciler
import valheim.discord.StateReader
import java.time.LocalDate

/**
 * The single consumer of the reconcile queue. On every request it observes a fresh snapshot, plans
 * the difference and applies it.
 */
class ReconcileLoop(
    private val queue: ReconcileQueue,
    private val reader: StateReader,
    private val executor: ActionExecutor,
    private val clock: () -> LocalDate = { LocalDate.now() },
) {
    suspend fun runForever() {
        while (true) {
            queue.awaitRequest()
            runOnce()
        }
    }

    /** Read -> decide -> act. Exposed separately so it can be unit-tested without a live loop. */
    internal suspend fun runOnce() {
        val snapshot = reader.readSnapshot()
        val actions = Reconciler.plan(snapshot, clock())
        if (actions.isNotEmpty()) {
            executor.apply(actions)
        }
    }
}
