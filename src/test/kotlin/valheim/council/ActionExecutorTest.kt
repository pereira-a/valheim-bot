package valheim.council

import valheim.council.domain.Action
import valheim.council.domain.Category
import valheim.council.domain.CouncilChannel
import valheim.council.domain.Member
import valheim.council.domain.Snapshot
import valheim.discord.DiscordGateway
import kotlinx.coroutines.test.runTest
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActionExecutorTest {

    private val councilId = 100L
    private val archiveId = 200L

    private fun executor(gateway: DiscordGateway) = ActionExecutor(gateway, councilId, archiveId)

    private fun channel(
        id: Long,
        category: Category,
        memberId: Long,
        name: String,
        archivedDate: LocalDate? = null,
    ) = CouncilChannel(id, category, name, memberId, archivedDate)

    @Test
    fun `create creates the channel grants access and pins the welcome message`() = runTest {
        val gateway = mock<DiscordGateway>()
        whenever(gateway.createChannel(any(), any(), any())).thenReturn(999L)

        val member = Member(42, "Foo Bar", raider = true)
        executor(gateway).apply(listOf(Action.Create(member)))

        verify(gateway).createChannel("council-foo-bar", councilId, "member:42")
        verify(gateway).grantMemberAccess(999L, 42L)

        val content = argumentCaptor<String>()
        verify(gateway).pinMessage(eq(999L), content.capture())
        assertTrue(content.firstValue.contains("<@42>"), "welcome message should mention the member")
    }

    @Test
    fun `archive moves renames revokes and tags the channel`() = runTest {
        val gateway = mock<DiscordGateway>()
        val member = Member(42, "Foo Bar")
        val ch = channel(10, Category.ACTIVE, 42, "council-foo-bar")
        val date = LocalDate.of(2026, 12, 14)

        executor(gateway).apply(listOf(Action.Archive(ch, member, date)))

        val order = inOrder(gateway)
        order.verify(gateway).moveChannel(10, archiveId)
        order.verify(gateway).renameChannel(10, "council-foo-bar-archived")
        order.verify(gateway).revokeMemberAccess(10, 42)
        order.verify(gateway).setTopic(10, "member:42 archived:2026-12-14")
    }

    @Test
    fun `archive of a departed member derives the name from the channel`() = runTest {
        val gateway = mock<DiscordGateway>()
        val ch = channel(10, Category.ACTIVE, 42, "council-foo-bar")
        val date = LocalDate.of(2026, 12, 14)

        executor(gateway).apply(listOf(Action.Archive(ch, null, date)))

        verify(gateway).renameChannel(10, "council-foo-bar-archived")
        verify(gateway).revokeMemberAccess(10, 42)
    }

    @Test
    fun `restore moves back renames grants and removes the archive tag`() = runTest {
        val gateway = mock<DiscordGateway>()
        val member = Member(42, "Foo Bar")
        val ch = channel(10, Category.ARCHIVE, 42, "council-foo-bar-archived", LocalDate.of(2026, 12, 14))

        executor(gateway).apply(listOf(Action.Restore(ch, member)))

        val order = inOrder(gateway)
        order.verify(gateway).grantMemberAccess(10, 42)
        order.verify(gateway).renameChannel(10, "council-foo-bar")
        order.verify(gateway).moveChannel(10, councilId)
        order.verify(gateway).setTopic(10, "member:42")
    }

    @Test
    fun `restore that fails on rename leaves the archive tag untouched and is skipped`() = runTest {
        val gateway = mock<DiscordGateway>()
        whenever(gateway.renameChannel(any(), any())).thenThrow(RuntimeException("rate limited"))

        val member = Member(42, "Foo Bar")
        val ch = channel(10, Category.ARCHIVE, 42, "council-foo-bar-archived", LocalDate.of(2026, 12, 14))

        // Must not propagate; the failed action is logged and skipped.
        executor(gateway).apply(listOf(Action.Restore(ch, member)))

        val order = inOrder(gateway)
        order.verify(gateway).grantMemberAccess(10, 42)
        order.verify(gateway).renameChannel(10, "council-foo-bar")
        verify(gateway, never()).moveChannel(any(), any())
        verify(gateway, never()).setTopic(any(), any())
    }

    @Test
    fun `a restore that fails on rename is still detected by the reconciler`() = runTest {
        val gateway = InMemoryGateway(councilId, archiveId, failRename = true)
        gateway.channels[10] = InMemoryGateway.Channel(
            id = 10,
            name = "council-foo-bar-archived",
            category = Category.ARCHIVE,
            topic = "member:42 archived:2026-12-14",
            memberId = 42,
        )

        val member = Member(42, "Foo Bar", raider = true)
        val ch = CouncilChannel(10, Category.ARCHIVE, "council-foo-bar-archived", 42, LocalDate.of(2026, 12, 14))
        executor(gateway).apply(listOf(Action.Restore(ch, member)))

        // The rename failed, so the channel still looks archived; the reconciler must still want Restore.
        val state = gateway.channels.getValue(10)
        val parsed = TopicCodec.parse(state.topic)!!
        val snapshot = Snapshot(
            members = listOf(member),
            channels = listOf(
                CouncilChannel(state.id, state.category, state.name, parsed.memberId.toLong(), parsed.archivedDate),
            ),
        )
        assertEquals(
            listOf<Action>(Action.Restore(snapshot.channels.first(), member)),
            Reconciler.plan(snapshot, LocalDate.of(2027, 1, 15)),
        )
    }

    @Test
    fun `delete deletes the channel`() = runTest {
        val gateway = mock<DiscordGateway>()
        val ch = channel(10, Category.ARCHIVE, 42, "council-foo-bar-archived", LocalDate.of(2026, 1, 1))

        executor(gateway).apply(listOf(Action.Delete(ch)))

        verify(gateway).deleteChannel(10)
    }

    @Test
    fun `a failing action is skipped and later actions still run`() = runTest {
        val gateway = mock<DiscordGateway>()
        whenever(gateway.createChannel(any(), any(), any())).thenThrow(RuntimeException("boom"))

        val member = Member(42, "Foo Bar", raider = true)
        val toDelete = channel(10, Category.ARCHIVE, 7, "council-user7-archived", LocalDate.of(2026, 1, 1))

        // Should not propagate the exception.
        executor(gateway).apply(listOf(Action.Create(member), Action.Delete(toDelete)))

        verify(gateway, times(1)).createChannel(any(), any(), any())
        verify(gateway).deleteChannel(10)
        verify(gateway, never()).grantMemberAccess(any(), any())
    }

    @Test
    fun `applying no actions does nothing`() = runTest {
        val gateway = mock<DiscordGateway>()
        executor(gateway).apply(emptyList())
        verify(gateway, never()).createChannel(any(), any(), any())
        verify(gateway, never()).deleteChannel(any())
    }

    /** Minimal in-memory gateway so tests can observe the Discord state left behind by an executor. */
    private class InMemoryGateway(
        private val councilId: Long,
        private val archiveId: Long,
        var failRename: Boolean = false,
    ) : DiscordGateway {
        data class Channel(
            val id: Long,
            var name: String,
            var category: Category,
            var topic: String,
            val memberId: Long,
        )

        val channels = mutableMapOf<Long, Channel>()

        override suspend fun createChannel(name: String, categoryId: Long, topic: String): Long {
            val id = (channels.keys.maxOrNull() ?: 0L) + 1
            channels[id] = Channel(id, name, category(categoryId), topic, memberId = 0L)
            return id
        }

        override suspend fun grantMemberAccess(channelId: Long, memberId: Long) = Unit

        override suspend fun revokeMemberAccess(channelId: Long, memberId: Long) = Unit

        override suspend fun pinMessage(channelId: Long, content: String) = Unit

        override suspend fun moveChannel(channelId: Long, categoryId: Long) {
            channels.getValue(channelId).category = category(categoryId)
        }

        override suspend fun renameChannel(channelId: Long, name: String) {
            if (failRename) throw RuntimeException("rename rate limited")
            channels.getValue(channelId).name = name
        }

        override suspend fun setTopic(channelId: Long, topic: String) {
            channels.getValue(channelId).topic = topic
        }

        override suspend fun deleteChannel(channelId: Long) {
            channels.remove(channelId)
        }

        private fun category(categoryId: Long): Category = when (categoryId) {
            councilId -> Category.ACTIVE
            archiveId -> Category.ARCHIVE
            else -> error("unknown category $categoryId")
        }
    }
}
