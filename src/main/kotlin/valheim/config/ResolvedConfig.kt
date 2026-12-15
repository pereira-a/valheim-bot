package valheim.config

/**
 * [Config] after [NameResolver] has turned the configured names into Discord snowflake ids.
 * Everything downstream (reader, gateway, listener) works with ids only.
 */
data class ResolvedConfig(
    val guildId: Long,
    val raiderRoleId: Long,
    val trialRoleId: Long,
    val officerRoleId: Long,
    val councilCategoryId: Long,
    val archiveCategoryId: Long,
)
