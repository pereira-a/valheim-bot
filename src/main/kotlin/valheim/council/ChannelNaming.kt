package valheim.council

/**
 * Derives Discord channel names from usernames, and (for archiving a channel whose owner left)
 * back from channel names. Names are cosmetic only and never used to identify the owner.
 */
object ChannelNaming {
    private const val PREFIX = "council-"
    private const val ARCHIVED_SUFFIX = "-archived"
    private val INVALID = Regex("""[^a-z0-9]+""")

    /** Lowercase and keep only `a-z0-9`; runs of anything else collapse to a single dash. */
    fun sanitize(username: String): String =
        username.lowercase().replace(INVALID, "-").trim('-')

    /**
     * Builds the active channel name. When the sanitized username is empty (for example an
     * emoji-only or non-latin display name), [fallback] is used instead so the channel still gets
     * a stable, non-colliding name.
     */
    fun active(username: String, fallback: String = ""): String {
        val sanitized = sanitize(username).ifEmpty { fallback }
        return PREFIX + sanitized
    }

    fun archived(username: String, fallback: String = ""): String =
        active(username, fallback) + ARCHIVED_SUFFIX

    /**
     * Best-effort inverse of [active]: strips the `council-` prefix and any `-archived` suffix.
     * Used only to rename a channel during archive when its owner has already left the guild and
     * no username is available.
     */
    fun usernameFromChannelName(name: String): String {
        val withoutSuffix = if (name.endsWith(ARCHIVED_SUFFIX)) {
            name.removeSuffix(ARCHIVED_SUFFIX)
        } else {
            name
        }
        return withoutSuffix.removePrefix(PREFIX)
    }
}
