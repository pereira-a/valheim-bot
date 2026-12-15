package valheim.council

import valheim.council.domain.Action
import valheim.council.domain.Category
import valheim.council.domain.CouncilChannel
import valheim.council.domain.Member
import valheim.council.domain.Snapshot
import java.time.LocalDate

/**
 * The decision core of the bot. Pure: no JDA, no I/O, no clock of its own.
 *
 * `plan(snapshot, now)` compares the roster with the council channels and returns the actions that
 * bring Discord in line. Running it twice in a row over an unchanged snapshot yields no actions the
 * second time.
 */
object Reconciler {
    /** Archived channels are deleted this many days after the date in their `archived:` tag. */
    const val RETENTION_DAYS: Long = 30

    fun plan(snapshot: Snapshot, now: LocalDate): List<Action> {
        val membersById = snapshot.members.associateBy { it.id }
        val eligibleById = snapshot.members.filter { it.eligible }.associateBy { it.id }
        val channelsByMember = snapshot.channels.groupBy { it.memberId }

        val actions = mutableListOf<Action>()

        // Every eligible member must end up with exactly one active channel.
        for ((memberId, member) in eligibleById) {
            val channels = channelsByMember[memberId].orEmpty()
            val active = channels.firstOrNull { it.category == Category.ACTIVE }
            val archived = channels.firstOrNull { it.category == Category.ARCHIVE }
            when {
                // Active but still carrying archive leftovers (a restore that was interrupted by an
                // older version of the bot): finish the restore. Restore is idempotent.
                active != null && hasArchiveLeftovers(active, member) -> actions += Action.Restore(active, member)
                // Already active: keep it (also covers Trial <-> Raider switches).
                active != null -> Unit
                // Archived: bring the existing channel back instead of creating a new one.
                archived != null -> actions += Action.Restore(archived, member)
                // Nothing: create.
                else -> actions += Action.Create(member)
            }
        }

        // Every channel owned by someone who is *not* eligible must leave the active category.
        for (channel in snapshot.channels) {
            if (channel.memberId in eligibleById) continue

            when (channel.category) {
                Category.ACTIVE -> actions += Action.Archive(channel, membersById[channel.memberId], now)

                Category.ARCHIVE -> {
                    val archivedDate = channel.archivedDate
                    if (archivedDate != null && !archivedDate.plusDays(RETENTION_DAYS).isAfter(now)) {
                        actions += Action.Delete(channel)
                    }
                }
            }
        }

        return actions
    }

    private fun hasArchiveLeftovers(channel: CouncilChannel, member: Member): Boolean =
        channel.archivedDate != null ||
            (channel.name.endsWith("-archived") && channel.name != ChannelNaming.active(member.username))
}
