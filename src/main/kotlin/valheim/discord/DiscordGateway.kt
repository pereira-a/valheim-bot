package valheim.discord

/**
 * The only point where the action executor touches Discord.
 *
 * Deliberately free of JDA types so the executor (and its tests) stay independent of the Discord
 * library. The JDA implementation lives in [JdaDiscordGateway].
 *
 * Methods are `suspend` because every call maps to one or more Discord REST requests; the executor
 * awaits each one before moving on, and JDA handles rate limiting underneath.
 */
interface DiscordGateway {
    /** Creates a text channel in a category with the given topic and returns the new channel id. */
    suspend fun createChannel(name: String, categoryId: Long, topic: String): Long

    /** Grants the member the fixed council-channel permission set on the channel. */
    suspend fun grantMemberAccess(channelId: Long, memberId: Long)

    /** Removes the member's permission override (access then falls back to the category). */
    suspend fun revokeMemberAccess(channelId: Long, memberId: Long)

    /** Sends [content] to the channel and pins it. */
    suspend fun pinMessage(channelId: Long, content: String)

    /**
     * Moves the channel to [categoryId], renames it and sets its topic in a single Discord update.
     *
     * Channel edits (name/topic/parent) are rate-limited by Discord to about two per ten minutes
     * per channel, so archive/restore must do all three in one request.
     */
    suspend fun updateChannel(channelId: Long, categoryId: Long, name: String, topic: String)

    suspend fun deleteChannel(channelId: Long)
}
