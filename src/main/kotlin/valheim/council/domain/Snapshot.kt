package valheim.council.domain

/**
 * A point-in-time view of the guild, read fresh on every reconcile. The bot keeps no state of its
 * own: everything the reconciler needs is here.
 */
data class Snapshot(
    val members: List<Member>,
    val channels: List<CouncilChannel>,
)
