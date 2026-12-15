package valheim.config

/**
 * Raw configuration loaded from the environment. Names (roles, categories) are resolved to Discord
 * ids later by [NameResolver], on startup, before the first reconcile.
 */
data class Config(
    val guildId: Long,
    val botToken: String,
    val raiderRoleName: String = DEFAULT_RAIDER_ROLE_NAME,
    val trialRoleName: String = DEFAULT_TRIAL_ROLE_NAME,
    val officerRoleName: String = DEFAULT_OFFICER_ROLE_NAME,
    val councilCategoryName: String = DEFAULT_COUNCIL_CATEGORY_NAME,
    val archiveCategoryName: String = DEFAULT_ARCHIVE_CATEGORY_NAME,
) {
    companion object {
        const val GUILD_ID = "GUILD_ID"
        const val BOT_TOKEN = "BOT_TOKEN"
        const val RAIDER_ROLE_NAME = "RAIDER_ROLE_NAME"
        const val TRIAL_ROLE_NAME = "TRIAL_ROLE_NAME"
        const val OFFICER_ROLE_NAME = "OFFICER_ROLE_NAME"
        const val COUNCIL_CATEGORY_NAME = "COUNCIL_CATEGORY_NAME"
        const val ARCHIVE_CATEGORY_NAME = "ARCHIVE_CATEGORY_NAME"

        const val DEFAULT_RAIDER_ROLE_NAME = "Raider"
        const val DEFAULT_TRIAL_ROLE_NAME = "Trial"
        const val DEFAULT_OFFICER_ROLE_NAME = "Officer"
        const val DEFAULT_COUNCIL_CATEGORY_NAME = "Council"
        const val DEFAULT_ARCHIVE_CATEGORY_NAME = "Council Archive"

        fun fromEnv(env: Map<String, String> = System.getenv()): Config {
            val guildId = env[GUILD_ID]?.toLongOrNull()
                ?: throw ConfigException("$GUILD_ID is required and must be a valid guild snowflake")
            val botToken = env[BOT_TOKEN]?.takeIf { it.isNotBlank() }
                ?: throw ConfigException("$BOT_TOKEN is required")
            return Config(
                guildId = guildId,
                botToken = botToken,
                raiderRoleName = env[RAIDER_ROLE_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_RAIDER_ROLE_NAME,
                trialRoleName = env[TRIAL_ROLE_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_TRIAL_ROLE_NAME,
                officerRoleName = env[OFFICER_ROLE_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_OFFICER_ROLE_NAME,
                councilCategoryName = env[COUNCIL_CATEGORY_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_COUNCIL_CATEGORY_NAME,
                archiveCategoryName = env[ARCHIVE_CATEGORY_NAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_ARCHIVE_CATEGORY_NAME,
            )
        }
    }
}
