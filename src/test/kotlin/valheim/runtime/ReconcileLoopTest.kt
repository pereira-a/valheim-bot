package valheim.runtime

import valheim.council.ActionExecutor
import valheim.council.domain.Action
import valheim.council.domain.Member
import valheim.council.domain.Snapshot
import valheim.discord.StateReader
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ReconcileLoopTest {

    @Test
    fun `runOnce reads plans and applies actions`() = runTest {
        val queue = ReconcileQueue()
        val reader = mock<StateReader>()
        val executor = mock<ActionExecutor>()
        val loop = ReconcileLoop(queue, reader, executor) { LocalDate.of(2026, 12, 14) }

        val member = Member(1, "Foo", raider = true)
        whenever(reader.readSnapshot()).thenReturn(Snapshot(listOf(member), emptyList()))

        loop.runOnce()

        val captor = argumentCaptor<List<Action>>()
        verify(executor).apply(captor.capture())
        assertEquals(listOf<Action>(Action.Create(member)), captor.firstValue)
    }

    @Test
    fun `runOnce skips the executor when there is nothing to do`() = runTest {
        val queue = ReconcileQueue()
        val reader = mock<StateReader>()
        val executor = mock<ActionExecutor>()
        val loop = ReconcileLoop(queue, reader, executor) { LocalDate.of(2026, 12, 14) }

        whenever(reader.readSnapshot()).thenReturn(Snapshot(emptyList(), emptyList()))

        loop.runOnce()

        verify(executor, never()).apply(any())
    }

    @Test
    fun `runForever processes requests`() = runTest {
        val queue = ReconcileQueue()
        val reader = mock<StateReader>()
        val executor = mock<ActionExecutor>()
        val loop = ReconcileLoop(queue, reader, executor) { LocalDate.of(2026, 12, 14) }

        whenever(reader.readSnapshot()).thenReturn(Snapshot(emptyList(), emptyList()))

        backgroundScope.launch { loop.runForever() }
        queue.request()
        runCurrent()

        verify(reader, atLeastOnce()).readSnapshot()
        verify(executor, never()).apply(any())
    }

    @Test
    fun `runForever survives a failing run and handles the next request`() = runTest {
        val queue = ReconcileQueue()
        val reader = mock<StateReader>()
        val executor = mock<ActionExecutor>()
        val loop = ReconcileLoop(queue, reader, executor) { LocalDate.of(2026, 12, 14) }

        val officer = Member(1, "Foo", raider = true, officer = true)
        val channel = valheim.council.domain.CouncilChannel(10, valheim.council.domain.Category.ACTIVE, "council-foo", 1, null)
        whenever(reader.readSnapshot())
            .thenThrow(RuntimeException("boom"))
            .thenReturn(Snapshot(listOf(officer), listOf(channel)))

        backgroundScope.launch { loop.runForever() }
        queue.request()
        runCurrent()
        queue.request()
        runCurrent()

        val captor = argumentCaptor<List<Action>>()
        verify(executor).apply(captor.capture())
        assertEquals(listOf<Action>(Action.Archive(channel, officer, LocalDate.of(2026, 12, 14))), captor.firstValue)
    }
}
