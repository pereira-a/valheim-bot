package valheim.council.domain

/**
 * A guild member as seen by the reconciler.
 *
 * Only the roster roles (Raider, Trial, Officer) matter; every other role is irrelevant to the
 * council-channel feature and is therefore not carried around.
 */
data class Member(
    val id: Long,
    val username: String,
    val raider: Boolean = false,
    val trial: Boolean = false,
    val officer: Boolean = false,
) {
    /**
     * A member is eligible for a council channel when they hold Raider or Trial and are not an
     * Officer. This is the single rule that drives the whole reconcile.
     */
    val eligible: Boolean
        get() = (raider || trial) && !officer
}
