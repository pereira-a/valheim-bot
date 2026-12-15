package valheim.council

import java.time.LocalDate

/**
 * Parsed form of a council channel topic.
 *
 * @param memberId the Discord user id from the `member:` tag (kept as a String here because that is
 *                 the shape it has inside the topic; the reader converts it to a Long).
 * @param archivedDate the date from the `archived:` tag, or null when absent or malformed.
 */
data class Topic(
    val memberId: String,
    val archivedDate: LocalDate?,
)

/**
 * Encodes and decodes the channel topics that carry the bot's only source of state:
 *
 * - active:   `member:<user id>`
 * - archived: `member:<user id> archived:<YYYY-MM-DD>`
 *
 * A topic with no valid `member:<digits>` tag is considered "not a council channel" and parses to
 * `null`, which is how channels the bot must never touch are filtered out.
 */
object TopicCodec {
    private val TOPIC = Regex("""member:(\d+)(?:\s+archived:(\d{4}-\d{2}-\d{2}))?""")

    fun parse(topic: String?): Topic? {
        if (topic == null) return null
        val match = TOPIC.find(topic.trim()) ?: return null
        val memberId = match.groupValues[1]
        val archivedDate = match.groupValues.getOrNull(2)
            ?.takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return Topic(memberId, archivedDate)
    }

    fun formatMember(memberId: Long): String = "member:$memberId"

    fun formatArchived(memberId: Long, date: LocalDate): String = "member:$memberId archived:$date"
}
