package valheim.council

import valheim.council.domain.Action
import valheim.council.domain.Category
import valheim.council.domain.CouncilChannel
import valheim.council.domain.Member
import valheim.council.domain.Snapshot
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReconcilerTest {

    private val now: LocalDate = LocalDate.of(2027, 1, 15)

    private fun member(
        id: Long,
        name: String = "user$id",
        raider: Boolean = false,
        trial: Boolean = false,
        officer: Boolean = false,
    ) = Member(id, name, raider, trial, officer)

    private fun channel(
        id: Long,
        category: Category,
        memberId: Long,
        name: String = "council-user$memberId",
        archivedDate: LocalDate? = null,
    ) = CouncilChannel(id, category, name, memberId, archivedDate)

    private fun activeChannel(id: Long, memberId: Long, name: String = "council-user$memberId") =
        channel(id, Category.ACTIVE, memberId, name)

    private fun archivedChannel(id: Long, memberId: Long, archivedDate: LocalDate) =
        channel(id, Category.ARCHIVE, memberId, archivedDate = archivedDate)

    private fun snapshot(members: List<Member>, channels: List<CouncilChannel>) =
        Snapshot(members, channels)

    // --- eligibility / create -------------------------------------------------------------

    @Test
    fun `trial member with no channel is created`() {
        val m = member(1, trial = true)
        val actions = Reconciler.plan(snapshot(listOf(m), emptyList()), now)
        assertEquals(listOf<Action>(Action.Create(m)), actions)
    }

    @Test
    fun `raider member with no channel is created`() {
        val m = member(1, raider = true)
        val actions = Reconciler.plan(snapshot(listOf(m), emptyList()), now)
        assertEquals(listOf<Action>(Action.Create(m)), actions)
    }

    @Test
    fun `member with both raider and trial is created once`() {
        val m = member(1, raider = true, trial = true)
        val actions = Reconciler.plan(snapshot(listOf(m), emptyList()), now)
        assertEquals(listOf<Action>(Action.Create(m)), actions)
    }

    @Test
    fun `officer is never eligible and gets nothing`() {
        val m = member(1, officer = true)
        assertTrue(Reconciler.plan(snapshot(listOf(m), emptyList()), now).isEmpty())
    }

    @Test
    fun `raider who is also officer is not eligible`() {
        val m = member(1, raider = true, officer = true)
        assertTrue(Reconciler.plan(snapshot(listOf(m), emptyList()), now).isEmpty())
    }

    // --- keep -----------------------------------------------------------------------------

    @Test
    fun `eligible member with an active channel is kept`() {
        val m = member(1, raider = true)
        val ch = activeChannel(10, 1)
        assertTrue(Reconciler.plan(snapshot(listOf(m), listOf(ch)), now).isEmpty())
    }

    @Test
    fun `promoting trial to raider keeps the same channel`() {
        val m = member(1, raider = true) // was trial, now raider
        val ch = activeChannel(10, 1)
        assertTrue(Reconciler.plan(snapshot(listOf(m), listOf(ch)), now).isEmpty())
    }

    @Test
    fun `demoting raider to trial keeps the same channel`() {
        val m = member(1, trial = true)
        val ch = activeChannel(10, 1)
        assertTrue(Reconciler.plan(snapshot(listOf(m), listOf(ch)), now).isEmpty())
    }

    // --- archive --------------------------------------------------------------------------

    @Test
    fun `losing the roster role archives the active channel`() {
        val m = member(1) // still in guild, but no roster role
        val ch = activeChannel(10, 1)
        val actions = Reconciler.plan(snapshot(listOf(m), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Archive(ch, m, now)), actions)
    }

    @Test
    fun `becoming officer archives the active channel`() {
        val m = member(1, officer = true)
        val ch = activeChannel(10, 1)
        val actions = Reconciler.plan(snapshot(listOf(m), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Archive(ch, m, now)), actions)
    }

    @Test
    fun `member who left archives the active channel with no member attached`() {
        val ch = activeChannel(10, 1)
        val actions = Reconciler.plan(snapshot(emptyList(), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Archive(ch, null, now)), actions)
    }

    // --- restore --------------------------------------------------------------------------

    @Test
    fun `eligible member with an archived channel is restored`() {
        val m = member(1, trial = true)
        val ch = archivedChannel(10, 1, LocalDate.of(2026, 12, 14))
        val actions = Reconciler.plan(snapshot(listOf(m), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Restore(ch, m)), actions)
    }

    @Test
    fun `restore wins over delete even when the archived channel is past retention`() {
        val m = member(1, raider = true)
        val ch = archivedChannel(10, 1, LocalDate.of(2026, 1, 1)) // way past 30 days
        val actions = Reconciler.plan(snapshot(listOf(m), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Restore(ch, m)), actions)
    }

    // --- delete ---------------------------------------------------------------------------

    @Test
    fun `archived channel older than 30 days is deleted`() {
        val ch = archivedChannel(10, 1, LocalDate.of(2026, 12, 1))
        val actions = Reconciler.plan(snapshot(emptyList(), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Delete(ch)), actions)
    }

    @Test
    fun `archived channel exactly 30 days old is deleted`() {
        val archived = now.minusDays(30)
        val ch = archivedChannel(10, 1, archived)
        val actions = Reconciler.plan(snapshot(emptyList(), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Delete(ch)), actions)
    }

    @Test
    fun `archived channel younger than 30 days is kept`() {
        val ch = archivedChannel(10, 1, now.minusDays(29))
        assertTrue(Reconciler.plan(snapshot(emptyList(), listOf(ch)), now).isEmpty())
    }

    @Test
    fun `archived channel with no archive date is never deleted`() {
        val ch = channel(10, Category.ARCHIVE, 1, archivedDate = null)
        assertTrue(Reconciler.plan(snapshot(emptyList(), listOf(ch)), now).isEmpty())
    }

    @Test
    fun `officer's archived channel past retention is deleted`() {
        val m = member(1, officer = true)
        val ch = archivedChannel(10, 1, LocalDate.of(2026, 1, 1))
        val actions = Reconciler.plan(snapshot(listOf(m), listOf(ch)), now)
        assertEquals(listOf<Action>(Action.Delete(ch)), actions)
    }

    @Test
    fun `officer's archived channel within retention is kept`() {
        val m = member(1, officer = true)
        val ch = archivedChannel(10, 1, now.minusDays(5))
        assertTrue(Reconciler.plan(snapshot(listOf(m), listOf(ch)), now).isEmpty())
    }

    // --- idempotency / empty --------------------------------------------------------------

    @Test
    fun `no members and no channels produce no actions`() {
        assertTrue(Reconciler.plan(snapshot(emptyList(), emptyList()), now).isEmpty())
    }

    @Test
    fun `running a second time over the same snapshot is a no-op`() {
        val m = member(1, trial = true)
        val ch = archivedChannel(10, 2, LocalDate.of(2026, 1, 1))
        val snap = snapshot(listOf(m), listOf(ch))
        val first = Reconciler.plan(snap, now)
        assertTrue(first.isNotEmpty())

        // Simulate the post-reconcile world: member 1 now has an active channel, and channel 10
        // was deleted.
        val reconciled = snapshot(
            listOf(m),
            listOf(activeChannel(20, 1)),
        )
        assertTrue(Reconciler.plan(reconciled, now).isEmpty())
    }

    @Test
    fun `a member's channel for another member is not confused`() {
        val m1 = member(1, trial = true)
        val m2 = member(2, trial = true)
        val ch2 = activeChannel(10, 2)
        val actions = Reconciler.plan(snapshot(listOf(m1, m2), listOf(ch2)), now)
        // m2 is already active; only m1 needs a channel.
        assertEquals(listOf<Action>(Action.Create(m1)), actions)
    }

    // --- half-restored channels -----------------------------------------------------------

    @Test
    fun `active channel of an eligible member that still has the archived tag is restored`() {
        val m = member(1, "Foo", raider = true)
        val ch = channel(10, Category.ACTIVE, 1, "council-foo", archivedDate = LocalDate.of(2026, 12, 14))
        assertEquals(listOf<Action>(Action.Restore(ch, m)), Reconciler.plan(snapshot(listOf(m), listOf(ch)), now))
    }

    @Test
    fun `active channel of an eligible member still named archived is restored`() {
        val m = member(1, "Foo", raider = true)
        val ch = activeChannel(10, 1, "council-foo-archived")
        assertEquals(listOf<Action>(Action.Restore(ch, m)), Reconciler.plan(snapshot(listOf(m), listOf(ch)), now))
    }

    @Test
    fun `a username that legitimately ends in archived is left alone`() {
        val m = member(1, "foo-archived", raider = true)
        val ch = activeChannel(10, 1, "council-foo-archived")
        assertTrue(Reconciler.plan(snapshot(listOf(m), listOf(ch)), now).isEmpty())
    }
}
