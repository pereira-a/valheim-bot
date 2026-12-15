package valheim.discord

import valheim.config.ResolvedConfig
import valheim.council.domain.Category
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.concrete.Category as JdaCategory
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StateReaderTest {

    private val config = ResolvedConfig(
        guildId = 1,
        raiderRoleId = 10,
        trialRoleId = 20,
        officerRoleId = 30,
        councilCategoryId = 40,
        archiveCategoryId = 50,
    )

    private fun role(id: Long): Role = mock<Role>().also { whenever(it.idLong).thenReturn(id) }

    private fun member(id: Long, name: String, vararg roleIds: Long): Member {
        val m = mock<Member>()
        val u = mock<User>()
        val roles = roleIds.map { role(it) }
        whenever(m.idLong).thenReturn(id)
        whenever(m.user).thenReturn(u)
        whenever(u.name).thenReturn(name)
        whenever(u.effectiveName).thenReturn(name)
        whenever(m.roles).thenReturn(roles)
        return m
    }

    private fun textChannel(id: Long, name: String, topic: String?): TextChannel {
        val ch = mock<TextChannel>()
        whenever(ch.idLong).thenReturn(id)
        whenever(ch.name).thenReturn(name)
        whenever(ch.topic).thenReturn(topic)
        return ch
    }

    private fun categoryWith(vararg channels: TextChannel): JdaCategory =
        mock<JdaCategory>().also { whenever(it.textChannels).thenReturn(channels.toList()) }

    private fun emptyCategory(): JdaCategory = categoryWith()

    @Test
    fun `maps members with their roster role flags`() {
        val guild = mock<Guild>()
        val raider = member(1, "raider1", 10)
        whenever(raider.user.effectiveName).thenReturn("Raider One")
        val trial = member(2, "TrialUser", 20)
        val officer = member(3, "OfficerUser", 30)
        val council = emptyCategory()
        val archive = emptyCategory()
        whenever(guild.members).thenReturn(listOf(raider, trial, officer))
        whenever(guild.getCategoryById(40)).thenReturn(council)
        whenever(guild.getCategoryById(50)).thenReturn(archive)

        val snapshot = StateReader(guild, config).readSnapshot()

        assertEquals(3, snapshot.members.size)
        val byId = snapshot.members.associateBy { it.id }
        assertTrue(byId[1L]!!.raider)
        assertEquals("Raider One", byId[1L]!!.username)
        assertTrue(byId[2L]!!.trial)
        assertTrue(byId[3L]!!.officer)
        assertFalse(byId[3L]!!.eligible)
    }

    @Test
    fun `drops channels without a valid member tag`() {
        val guild = mock<Guild>()
        val council = categoryWith(
            textChannel(10, "council-foo", "member:1"),
            textChannel(11, "council-bar", "no member tag here"),
        )
        val archive = emptyCategory()
        whenever(guild.members).thenReturn(emptyList())
        whenever(guild.getCategoryById(40)).thenReturn(council)
        whenever(guild.getCategoryById(50)).thenReturn(archive)

        val snapshot = StateReader(guild, config).readSnapshot()

        assertEquals(1, snapshot.channels.size)
        assertEquals(10L, snapshot.channels[0].id)
        assertEquals(Category.ACTIVE, snapshot.channels[0].category)
    }

    @Test
    fun `assigns category and parses the archive date from the topic`() {
        val guild = mock<Guild>()
        val council = categoryWith(textChannel(10, "council-a", "member:1"))
        val archive = categoryWith(textChannel(20, "council-b-archived", "member:2 archived:2026-12-14"))
        whenever(guild.members).thenReturn(emptyList())
        whenever(guild.getCategoryById(40)).thenReturn(council)
        whenever(guild.getCategoryById(50)).thenReturn(archive)

        val snapshot = StateReader(guild, config).readSnapshot()

        assertEquals(2, snapshot.channels.size)
        val active = snapshot.channels.first { it.id == 10L }
        val archived = snapshot.channels.first { it.id == 20L }
        assertEquals(Category.ACTIVE, active.category)
        assertEquals(Category.ARCHIVE, archived.category)
        assertEquals(2026, archived.archivedDate!!.year)
        assertEquals(12, archived.archivedDate!!.monthValue)
        assertEquals(14, archived.archivedDate!!.dayOfMonth)
    }
}
