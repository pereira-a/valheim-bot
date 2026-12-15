package valheim.council

import valheim.council.domain.Action
import valheim.discord.DiscordGateway
import org.slf4j.LoggerFactory

/**
 * Turns [Action]s into [DiscordGateway] calls.
 *
 * The gateway is the only Discord dependency here, so the executor is fully unit-testable with a
 * Mockito mock. Actions are applied one at a time; a failed action is logged and skipped so the
 * next reconcile can retry it naturally (the state still differs).
 */
class ActionExecutor(
    private val gateway: DiscordGateway,
    private val councilCategoryId: Long,
    private val archiveCategoryId: Long,
) {
    private val log = LoggerFactory.getLogger(ActionExecutor::class.java)

    suspend fun apply(actions: List<Action>) {
        for (action in actions) {
            try {
                when (action) {
                    is Action.Create -> create(action)
                    is Action.Archive -> archive(action)
                    is Action.Restore -> restore(action)
                    is Action.Delete -> delete(action)
                }
            } catch (e: Exception) {
                log.warn("Failed to apply action ${action::class.simpleName}; it will be retried on the next reconcile", e)
            }
        }
    }

    private suspend fun create(action: Action.Create) {
        val member = action.member
        val name = ChannelNaming.active(member.username)
        val topic = TopicCodec.formatMember(member.id)
        val channelId = gateway.createChannel(name, councilCategoryId, topic)
        gateway.grantMemberAccess(channelId, member.id)
        gateway.pinMessage(channelId, welcomeMessage(member))
        log.info("Created council channel {} for member {}", channelId, member.id)
    }

    private suspend fun archive(action: Action.Archive) {
        val channel = action.channel
        val username = action.member?.username ?: ChannelNaming.usernameFromChannelName(channel.name)
        val newName = ChannelNaming.archived(username)
        val topic = TopicCodec.formatArchived(channel.memberId, action.archiveDate)
        gateway.moveChannel(channel.id, archiveCategoryId)
        gateway.renameChannel(channel.id, newName)
        gateway.revokeMemberAccess(channel.id, channel.memberId)
        gateway.setTopic(channel.id, topic)
        log.info("Archived council channel {} for member {}", channel.id, channel.memberId)
    }

    private suspend fun restore(action: Action.Restore) {
        val channel = action.channel
        val member = action.member
        val newName = ChannelNaming.active(member.username)
        val topic = TopicCodec.formatMember(channel.memberId)
        // Order matters: the `archived:` tag is cleared last so a restore that fails part-way
        // (e.g. on the rename) is still detectable as "active channel with an archivedDate" and
        // gets retried by the reconciler instead of being left stuck with a `-archived` suffix.
        gateway.grantMemberAccess(channel.id, channel.memberId)
        gateway.renameChannel(channel.id, newName)
        gateway.moveChannel(channel.id, councilCategoryId)
        gateway.setTopic(channel.id, topic)
        log.info("Restored council channel {} for member {}", channel.id, channel.memberId)
    }

    private suspend fun delete(action: Action.Delete) {
        val channel = action.channel
        gateway.deleteChannel(channel.id)
        log.info("Deleted archived council channel {} for member {}", channel.id, channel.memberId)
    }

    private fun welcomeMessage(member: valheim.council.domain.Member): String =
        "Hi <@${member.id}>, this is your Council channel.\n" +
            "It is a private space between you and the officer team. Only you and the officers can see it.\n" +
            "Use it for anything you want to bring to the officers: feedback, absences, questions or concerns."
}
