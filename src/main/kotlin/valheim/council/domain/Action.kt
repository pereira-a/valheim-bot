package valheim.council.domain

import java.time.LocalDate

/**
 * A single correction the executor should apply to bring Discord in line with the roster.
 *
 * The reconciler only produces these; it never touches Discord. The executor is the only place
 * that knows how to turn them into Discord API calls.
 */
sealed interface Action {
    /** The member became eligible and has no channel (active or archived). */
    data class Create(val member: Member) : Action

    /**
     * The member is no longer eligible (or left). [member] is null when the member is no longer in
     * the guild, in which case the executor derives the rename from the channel's current name.
     */
    data class Archive(
        val channel: CouncilChannel,
        val member: Member?,
        val archiveDate: LocalDate,
    ) : Action

    /** An eligible member has an archived channel that should be brought back to Council. */
    data class Restore(val channel: CouncilChannel, val member: Member) : Action

    /** An archived channel that has passed the retention window. */
    data class Delete(val channel: CouncilChannel) : Action
}
