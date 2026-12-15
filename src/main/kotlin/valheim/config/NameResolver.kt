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
        val normalized = normalize(name)
        val matches = guild.roles.filter { normalize(it.name) == normalized }
        return when (matches.size) {
            0 -> throw ConfigException("Role '$name' not found in guild")
            1 -> matches[0].idLong
            else -> throw ConfigException("Role name '$name' is ambiguous: ${matches.size} roles match")
        }
    }

    /**
     * Strips leading and trailing code points that are not letters or digits (emoji, variation
     * selectors, ZWJ, spaces, punctuation) so that decorated role names such as "👑 Officer" match
     * the configured name "Officer".
     */
    private fun normalize(name: String): String {
        val codePoints = name.codePoints().toArray()
        var start = 0
        var end = codePoints.size - 1
        while (start <= end && !Character.isLetterOrDigit(codePoints[start])) start++
        while (end >= start && !Character.isLetterOrDigit(codePoints[end])) end--
        if (start > end) return ""
        return String(codePoints, start, end - start + 1)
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
