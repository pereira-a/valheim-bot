package valheim.config

import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.entities.channel.concrete.Category
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class NameResolverTest {

    private fun role(id: Long): Role = mock<Role>().also { whenever(it.idLong).thenReturn(id) }

    private fun category(id: Long): Category = mock<Category>().also { whenever(it.idLong).thenReturn(id) }

    private fun config() = Config(guildId = 1, botToken = "tok")

    @Test
    fun `resolves every name to a unique id`() {
        val guild = mock<Guild>()
        val raider = role(10)
        val trial = role(20)
        val officer = role(30)
        val council = category(40)
        val archive = category(50)

        whenever(guild.getRolesByName("⚔️ Raider", false)).thenReturn(listOf(raider))
        whenever(guild.getRolesByName("🌱 Trial", false)).thenReturn(listOf(trial))
        whenever(guild.getRolesByName("👑 Officer", false)).thenReturn(listOf(officer))
        whenever(guild.getCategoriesByName("Council", false)).thenReturn(listOf(council))
        whenever(guild.getCategoriesByName("Council Archive", false)).thenReturn(listOf(archive))

        val resolved = NameResolver().resolve(guild, config())

        assertEquals(10L, resolved.raiderRoleId)
        assertEquals(20L, resolved.trialRoleId)
        assertEquals(30L, resolved.officerRoleId)
        assertEquals(40L, resolved.councilCategoryId)
        assertEquals(50L, resolved.archiveCategoryId)
        assertEquals(1L, resolved.guildId)
    }

    @Test
    fun `a missing role stops the bot with a clear message`() {
        val guild = mock<Guild>()
        whenever(guild.getRolesByName("⚔️ Raider", false)).thenReturn(emptyList())

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("⚔️ Raider"), e.message)
    }

    @Test
    fun `an ambiguous role stops the bot with a clear message`() {
        val guild = mock<Guild>()
        val a = role(10)
        val b = role(11)
        whenever(guild.getRolesByName("⚔️ Raider", false)).thenReturn(listOf(a, b))

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("ambiguous"), e.message)
    }

    @Test
    fun `a missing category stops the bot with a clear message`() {
        val guild = mock<Guild>()
        val raider = role(10)
        val trial = role(20)
        val officer = role(30)
        whenever(guild.getRolesByName("⚔️ Raider", false)).thenReturn(listOf(raider))
        whenever(guild.getRolesByName("🌱 Trial", false)).thenReturn(listOf(trial))
        whenever(guild.getRolesByName("👑 Officer", false)).thenReturn(listOf(officer))
        whenever(guild.getCategoriesByName("Council", false)).thenReturn(emptyList())

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("Council"), e.message)
    }

    @Test
    fun `an ambiguous category stops the bot with a clear message`() {
        val guild = mock<Guild>()
        val raider = role(10)
        val trial = role(20)
        val officer = role(30)
        val a = category(40)
        val b = category(41)
        whenever(guild.getRolesByName("⚔️ Raider", false)).thenReturn(listOf(raider))
        whenever(guild.getRolesByName("🌱 Trial", false)).thenReturn(listOf(trial))
        whenever(guild.getRolesByName("👑 Officer", false)).thenReturn(listOf(officer))
        whenever(guild.getCategoriesByName("Council", false)).thenReturn(listOf(a, b))

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("ambiguous"), e.message)
    }
}
