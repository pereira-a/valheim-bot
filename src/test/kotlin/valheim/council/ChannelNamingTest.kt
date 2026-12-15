package valheim.council

import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelNamingTest {

    @Test
    fun `sanitizes to lowercase`() {
        assertEquals("foo", ChannelNaming.sanitize("Foo"))
        assertEquals("foo", ChannelNaming.sanitize("FOO"))
    }

    @Test
    fun `replaces non alphanumeric runs with a single dash`() {
        assertEquals("foo-bar", ChannelNaming.sanitize("foo bar"))
        assertEquals("foo-bar", ChannelNaming.sanitize("foo_bar"))
        assertEquals("john-doe", ChannelNaming.sanitize("John_Doe"))
        assertEquals("a-b", ChannelNaming.sanitize("a   b"))
    }

    @Test
    fun `trims leading and trailing dashes`() {
        assertEquals("foo", ChannelNaming.sanitize(" foo "))
        assertEquals("foo", ChannelNaming.sanitize("!!!foo!!!"))
    }

    @Test
    fun `builds active and archived names`() {
        assertEquals("council-foo", ChannelNaming.active("Foo"))
        assertEquals("council-foo-archived", ChannelNaming.archived("Foo"))
    }

    @Test
    fun `recovers username from an active channel name`() {
        assertEquals("foo", ChannelNaming.usernameFromChannelName("council-foo"))
    }

    @Test
    fun `recovers username from an archived channel name`() {
        assertEquals("foo", ChannelNaming.usernameFromChannelName("council-foo-archived"))
    }
}
