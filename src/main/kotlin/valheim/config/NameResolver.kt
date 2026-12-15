package valheim.config

import net.dv8tion.jda.api.entities.Guild

/**
 * Resolves configured role and category names to Discord ids.
 *
 * Matching is exact and case-sensitive. A name that matches nothing or more than one entity stops
 * the bot: it never guesses. Renaming a role or category in Discord requires updating the config
 * and restarting.
 */
class NameResolver {
    fun resolve(guild: Guild, config: Config): ResolvedConfig = ResolvedConfig(
        guildId = config.guildId,
        raiderRoleId = resolveRole(guild, config.raiderRoleName),
        trialRoleId = resolveRole(guild, config.trialRoleName),
        officerRoleId = resolveRole(guild, config.officerRoleName),
        councilCategoryId = resolveCategory(guild, config.councilCategoryName),
        archiveCategoryId = resolveCategory(guild, config.archiveCategoryName),
    )

    private fun resolveRole(guild: Guild, name: String): Long {
        val matches = guild.getRolesByName(name, false)
        return when (matches.size) {
            0 -> throw ConfigException("Role '$name' not found in guild")
            1 -> matches[0].idLong
            else -> throw ConfigException("Role name '$name' is ambiguous: ${matches.size} roles match")
        }
    }

    private fun resolveCategory(guild: Guild, name: String): Long {
        val matches = guild.getCategoriesByName(name, false)
        return when (matches.size) {
            0 -> throw ConfigException("Category '$name' not found in guild")
            1 -> matches[0].idLong
            else -> throw ConfigException("Category name '$name' is ambiguous: ${matches.size} categories match")
        }
    }
}
