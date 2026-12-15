package valheim.discord

import valheim.config.ResolvedConfig
import valheim.runtime.ReconcileQueue
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.test.Test
import kotlin.test.assertEquals

class ReconcileTriggerListenerTest {
    private val config = ResolvedConfig(1, 10, 20, 30, 40, 50)

    private fun role(id: Long) = mock<Role>().also { whenever(it.idLong).thenReturn(id) }

    private suspend fun requested(queue: ReconcileQueue): Boolean =
        withTimeoutOrNull(1) { queue.awaitRequest() } != null

    @Test
    fun `adding the officer role requests a reconcile`() = runTest {
        val queue = ReconcileQueue()
        val event = mock<GuildMemberRoleAddEvent>()
        val roles = listOf(role(30))
        whenever(event.roles).thenReturn(roles)
        ReconcileTriggerListener(queue, config).onGuildMemberRoleAdd(event)
        assertEquals(true, requested(queue))
    }

    @Test
    fun `removing a roster role requests a reconcile`() = runTest {
        val queue = ReconcileQueue()
        val event = mock<GuildMemberRoleRemoveEvent>()
        val roles = listOf(role(10))
        whenever(event.roles).thenReturn(roles)
        ReconcileTriggerListener(queue, config).onGuildMemberRoleRemove(event)
        assertEquals(true, requested(queue))
    }

    @Test
    fun `an unrelated role does not request a reconcile`() = runTest {
        val queue = ReconcileQueue()
        val event = mock<GuildMemberRoleAddEvent>()
        val roles = listOf(role(999))
        whenever(event.roles).thenReturn(roles)
        ReconcileTriggerListener(queue, config).onGuildMemberRoleAdd(event)
        assertEquals(false, requested(queue))
    }
}
