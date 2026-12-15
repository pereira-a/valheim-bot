package valheim.runtime

import kotlinx.coroutines.channels.Channel

/**
 * A conflated request channel.
 *
 * - **No overlap:** the single consumer only takes one request at a time.
 * - **No lost requests:** a request that arrives mid-run leaves one pending item, so exactly one
 *   more run happens after.
 * - **No pile-up:** ten requests during a run still produce a single follow-up run.
 */
class ReconcileQueue {
    private val channel = Channel<Unit>(Channel.CONFLATED)

    /** Non-suspending; safe to call from a JDA event listener thread. */
    fun request() {
        channel.trySend(Unit)
    }

    /** Suspends until at least one request is pending, then consumes it. */
    suspend fun awaitRequest() {
        channel.receive()
    }
}
