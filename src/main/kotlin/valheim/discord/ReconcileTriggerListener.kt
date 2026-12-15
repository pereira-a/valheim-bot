package valheim.discord

import valheim.config.ResolvedConfig
import valheim.runtime.ReconcileQueue
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.events.guild.GuildBanEvent
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent
import net.dv8tion.jda.api.hooks.ListenerAdapter

/**
 * Watches for the Discord events that can change eligibility and requests a reconcile for each.
 *
 * The listener never does any work itself: it only enqueues. The conflated queue turns bursts of
 * events into a single follow-up run.
 */
class ReconcileTriggerListener(
    private val queue: ReconcileQueue,
    private val config: ResolvedConfig,
) : ListenerAdapter() {

    override fun onGuildMemberRoleAdd(event: GuildMemberRoleAddEvent) {
        if (event.roles.any { isRosterRole(it) }) queue.request()
    }

    override fun onGuildMemberRoleRemove(event: GuildMemberRoleRemoveEvent) {
        if (event.roles.any { isRosterRole(it) }) queue.request()
    }

    /** Leave, kick or ban all surface as a member removal. */
    override fun onGuildMemberRemove(event: GuildMemberRemoveEvent) {
        queue.request()
    }

    /** A ban also fires its own event; harmless to enqueue twice because the queue conflates. */
    override fun onGuildBan(event: GuildBanEvent) {
        queue.request()
    }

    private fun isRosterRole(role: Role): Boolean =
        role.idLong == config.raiderRoleId ||
            role.idLong == config.trialRoleId ||
            role.idLong == config.officerRoleId
}
