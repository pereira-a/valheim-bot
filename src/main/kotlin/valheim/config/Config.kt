package valheim.config

/**
 * Raw configuration loaded from the environment. Names (roles, categories) are resolved to Discord
 * ids later by [NameResolver], on startup, before the first reconcile.
 */
data class Config(
    val guildId: Long,
    val botToken: String,
    val raiderRoleName: String = "⚔️ Raider",
    val trialRoleName: String = "🌱 Trial",
    val officerRoleName: String = "👑 Officer",
    val councilCategoryName: String = "Council",
    val archiveCategoryName: String = "Council Archive",
) {
    companion object {
        const val GUILD_ID = "GUILD_ID"
        const val BOT_TOKEN = "BOT_TOKEN"
        const val RAIDER_ROLE_NAME = "RAIDER_ROLE_NAME"
        const val TRIAL_ROLE_NAME = "TRIAL_ROLE_NAME"
        const val OFFICER_ROLE_NAME = "OFFICER_ROLE_NAME"
        const val COUNCIL_CATEGORY_NAME = "COUNCIL_CATEGORY_NAME"
        const val ARCHIVE_CATEGORY_NAME = "ARCHIVE_CATEGORY_NAME"

        fun fromEnv(env: Map<String, String> = System.getenv()): Config {
            val guildId = env[GUILD_ID]?.toLongOrNull()
                ?: throw ConfigException("$GUILD_ID is required and must be a valid guild snowflake")
            val botToken = env[BOT_TOKEN]?.takeIf { it.isNotBlank() }
                ?: throw ConfigException("$BOT_TOKEN is required")
            return Config(
                guildId = guildId,
                botToken = botToken,
                raiderRoleName = env[RAIDER_ROLE_NAME] ?: "⚔️ Raider",
                trialRoleName = env[TRIAL_ROLE_NAME] ?: "🌱 Trial",
                officerRoleName = env[OFFICER_ROLE_NAME] ?: "👑 Officer",
                councilCategoryName = env[COUNCIL_CATEGORY_NAME] ?: "Council",
                archiveCategoryName = env[ARCHIVE_CATEGORY_NAME] ?: "Council Archive",
            )
        }
    }
}
