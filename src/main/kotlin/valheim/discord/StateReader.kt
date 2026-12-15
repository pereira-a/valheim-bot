package valheim.discord

import valheim.config.ResolvedConfig
import valheim.council.TopicCodec
import valheim.council.domain.Category
import valheim.council.domain.CouncilChannel
import valheim.council.domain.Member
import valheim.council.domain.Snapshot
import net.dv8tion.jda.api.entities.Guild

/**
 * Builds a [Snapshot] from JDA caches. Requires the full member cache (GUILD_MEMBERS intent +
 * chunking), which the startup wiring guarantees before the first reconcile.
 */
class StateReader(
    private val guild: Guild,
    private val config: ResolvedConfig,
) {
    fun readSnapshot(): Snapshot = Snapshot(members = readMembers(), channels = readChannels())

    private fun readMembers(): List<Member> =
        guild.members
            .filter { member ->
                member.roles.any { role ->
                    role.idLong == config.raiderRoleId ||
                        role.idLong == config.trialRoleId ||
                        role.idLong == config.officerRoleId
                }
            }
            .map { member ->
                Member(
                    id = member.idLong,
                    username = member.user.effectiveName,
                    raider = member.roles.any { it.idLong == config.raiderRoleId },
                    trial = member.roles.any { it.idLong == config.trialRoleId },
                    officer = member.roles.any { it.idLong == config.officerRoleId },
                )
            }

    private fun readChannels(): List<CouncilChannel> {
        val channels = mutableListOf<CouncilChannel>()
        guild.getCategoryById(config.councilCategoryId)?.let { category ->
            category.textChannels.forEach { channel ->
                addChannel(channels, channel.idLong, channel.name, channel.topic, Category.ACTIVE)
            }
        }
        guild.getCategoryById(config.archiveCategoryId)?.let { category ->
            category.textChannels.forEach { channel ->
                addChannel(channels, channel.idLong, channel.name, channel.topic, Category.ARCHIVE)
            }
        }
        return channels
    }

    private fun addChannel(
        out: MutableList<CouncilChannel>,
        id: Long,
        name: String,
        topic: String?,
        category: Category,
    ) {
        val parsed = TopicCodec.parse(topic) ?: return // no valid member tag -> never touch it
        out += CouncilChannel(
            id = id,
            category = category,
            name = name,
            memberId = parsed.memberId.toLong(),
            archivedDate = parsed.archivedDate,
        )
    }
}
