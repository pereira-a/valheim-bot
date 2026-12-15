package valheim.council

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TopicCodecTest {

    @Test
    fun `parses an active topic`() {
        val topic = TopicCodec.parse("member:123456789012345678")
        assertEquals("123456789012345678", topic?.memberId)
        assertNull(topic?.archivedDate)
    }

    @Test
    fun `parses an archived topic`() {
        val topic = TopicCodec.parse("member:123456789012345678 archived:2026-12-14")
        assertEquals("123456789012345678", topic?.memberId)
        assertEquals(LocalDate.of(2026, 12, 14), topic?.archivedDate)
    }

    @Test
    fun `ignores surrounding whitespace`() {
        val topic = TopicCodec.parse("  member:1 archived:2026-12-14  ")
        assertEquals("1", topic?.memberId)
        assertEquals(LocalDate.of(2026, 12, 14), topic?.archivedDate)
    }

    @Test
    fun `returns null when there is no member tag`() {
        assertNull(TopicCodec.parse(null))
        assertNull(TopicCodec.parse(""))
        assertNull(TopicCodec.parse("just some random topic"))
    }

    @Test
    fun `returns null when the member tag is not a numeric id`() {
        assertNull(TopicCodec.parse("member:notanid"))
    }

    @Test
    fun `treats a malformed archive date as absent`() {
        val topic = TopicCodec.parse("member:1 archived:not-a-date")
        assertEquals("1", topic?.memberId)
        assertNull(topic?.archivedDate)
    }

    @Test
    fun `treats an out-of-range archive date as absent`() {
        val topic = TopicCodec.parse("member:1 archived:2026-13-40")
        assertEquals("1", topic?.memberId)
        assertNull(topic?.archivedDate)
    }

    @Test
    fun `formats member and archived topics`() {
        assertEquals("member:42", TopicCodec.formatMember(42))
        assertEquals("member:42 archived:2026-12-14", TopicCodec.formatArchived(42, LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun `round-trips a formatted archived topic`() {
        val formatted = TopicCodec.formatArchived(123, LocalDate.of(2026, 12, 14))
        val parsed = TopicCodec.parse(formatted)
        assertEquals("123", parsed?.memberId)
        assertEquals(LocalDate.of(2026, 12, 14), parsed?.archivedDate)
    }
}
