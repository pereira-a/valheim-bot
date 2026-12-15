package valheim.discord

import dev.minn.jda.ktx.coroutines.await
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.entities.Guild
import java.util.EnumSet

/**
 * JDA-backed [DiscordGateway].
 *
 * Permission rules for the member overwrite come from the feature spec: View Channel, Send
 * Messages, Read Message History, Attach Files, Add Reactions. The category-level permissions are
 * assumed to be configured manually (everyone denied, officers allowed), so the bot only manages
 * the per-member override.
 */
class JdaDiscordGateway(private val guild: Guild) : DiscordGateway {

    private val memberPermissions: EnumSet<Permission> = EnumSet.of(
        Permission.VIEW_CHANNEL,
        Permission.MESSAGE_SEND,
        Permission.MESSAGE_HISTORY,
        Permission.MESSAGE_ATTACH_FILES,
        Permission.MESSAGE_ADD_REACTION,
    )

    override suspend fun createChannel(name: String, categoryId: Long, topic: String): Long {
        val category = requireCategory(categoryId)
        val channel = guild.createTextChannel(name, category).setTopic(topic).await()
        return channel.idLong
    }

    override suspend fun grantMemberAccess(channelId: Long, memberId: Long) {
        val channel = guild.getTextChannelById(channelId) ?: return
        val member = guild.getMemberById(memberId) ?: return
        channel.upsertPermissionOverride(member).setAllowed(memberPermissions).await()
    }

    override suspend fun revokeMemberAccess(channelId: Long, memberId: Long) {
        val channel = guild.getTextChannelById(channelId) ?: return
        // A member who has left the guild no longer has access anyway (Discord revokes it), so a
        // missing member is simply a no-op here.
        val member = guild.getMemberById(memberId) ?: return
        channel.getPermissionOverride(member)?.delete()?.await()
    }

    override suspend fun pinMessage(channelId: Long, content: String) {
        val channel = guild.getTextChannelById(channelId) ?: return
        channel.sendMessage(content).await().pin().await()
    }

    override suspend fun moveChannel(channelId: Long, categoryId: Long) {
        val channel = guild.getTextChannelById(channelId) ?: return
        channel.manager.setParent(requireCategory(categoryId)).await()
    }

    override suspend fun renameChannel(channelId: Long, name: String) {
        val channel = guild.getTextChannelById(channelId) ?: return
        channel.manager.setName(name).await()
    }

    override suspend fun setTopic(channelId: Long, topic: String) {
        val channel = guild.getTextChannelById(channelId) ?: return
        channel.manager.setTopic(topic).await()
    }

    override suspend fun deleteChannel(channelId: Long) {
        val channel = guild.getTextChannelById(channelId) ?: return
        channel.delete().await()
    }

    private fun requireCategory(categoryId: Long) =
        guild.getCategoryById(categoryId)
            ?: throw IllegalStateException("Category $categoryId not found in guild ${guild.idLong}")
}
