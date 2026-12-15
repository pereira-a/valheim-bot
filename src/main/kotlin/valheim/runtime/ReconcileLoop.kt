package valheim.runtime

import valheim.council.ActionExecutor
import valheim.council.Reconciler
import valheim.discord.StateReader
import kotlinx.coroutines.CancellationException
import org.slf4j.LoggerFactory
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
    private val log = LoggerFactory.getLogger(ReconcileLoop::class.java)

    suspend fun runForever() {
        while (true) {
            queue.awaitRequest()
            try {
                runOnce()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // One bad run (e.g. an unreadable snapshot) must not kill the loop: the bot would
                // silently stop reacting to every later role change until restarted.
                log.error("Reconcile run failed; waiting for the next request", e)
            }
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
