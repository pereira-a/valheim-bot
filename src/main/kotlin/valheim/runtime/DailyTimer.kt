package valheim.runtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Guarantees a reconcile happens at least once a day, so archived channels past the retention
 * window get deleted even on a quiet day with no Discord events.
 */
class DailyTimer(
    private val queue: ReconcileQueue,
    private val scope: CoroutineScope,
    private val period: Duration = 24.hours,
) {
    fun start() {
        scope.launch {
            while (true) {
                delay(period)
                queue.request()
            }
        }
    }
}
