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

    private fun role(id: Long, name: String): Role = mock<Role>().also {
        whenever(it.idLong).thenReturn(id)
        whenever(it.name).thenReturn(name)
    }

    private fun category(id: Long): Category = mock<Category>().also { whenever(it.idLong).thenReturn(id) }

    private fun guildWithRoles(vararg roles: Role): Guild = mock<Guild>().also {
        whenever(it.roles).thenReturn(roles.toList())
    }

    private fun Guild.withCategories(council: List<Category>, archive: List<Category>): Guild {
        whenever(getCategoriesByName("Council", false)).thenReturn(council)
        whenever(getCategoriesByName("Council Archive", false)).thenReturn(archive)
        return this
    }

    private fun config(
        raiderRoleName: String = "Raider",
        trialRoleName: String = "Trial",
        officerRoleName: String = "Officer",
    ) = Config(
        guildId = 1,
        botToken = "tok",
        raiderRoleName = raiderRoleName,
        trialRoleName = trialRoleName,
        officerRoleName = officerRoleName,
    )

    @Test
    fun `resolves every name to a unique id`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "Officer"),
        ).withCategories(listOf(category(40)), listOf(category(50)))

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
        val guild = guildWithRoles()

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("Raider"), e.message)
    }

    @Test
    fun `an ambiguous role stops the bot with a clear message`() {
        val guild = guildWithRoles(role(10, "Raider"), role(11, "Raider"))

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("ambiguous"), e.message)
    }

    @Test
    fun `a missing category stops the bot with a clear message`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "Officer"),
        ).withCategories(emptyList(), emptyList())

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("Council"), e.message)
    }

    @Test
    fun `an ambiguous category stops the bot with a clear message`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "Officer"),
        ).withCategories(listOf(category(40), category(41)), listOf(category(50)))

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("ambiguous"), e.message)
    }

    @Test
    fun `roles with leading emoji resolve to the plain configured name`() {
        val guild = guildWithRoles(
            role(10, "👑 Officer"),
            role(20, "🌱 Trial"),
            role(30, "⚔️ Raider"),
        ).withCategories(listOf(category(40)), listOf(category(50)))

        val resolved = NameResolver().resolve(guild, config())

        assertEquals(10L, resolved.officerRoleId)
        assertEquals(20L, resolved.trialRoleId)
        assertEquals(30L, resolved.raiderRoleId)
    }

    @Test
    fun `plain role name still resolves`() {
        val guild = guildWithRoles(role(30, "Officer"), role(10, "Raider"), role(20, "Trial"))
            .withCategories(listOf(category(40)), listOf(category(50)))

        val resolved = NameResolver().resolve(guild, config())

        assertEquals(30L, resolved.officerRoleId)
    }

    @Test
    fun `configured name with emoji resolves to the decorated role`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "👑 Officer"),
        ).withCategories(listOf(category(40)), listOf(category(50)))

        val resolved = NameResolver().resolve(guild, config(officerRoleName = "👑 Officer"))

        assertEquals(30L, resolved.officerRoleId)
    }

    @Test
    fun `decorated and plain role names colliding is ambiguous`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "👑 Officer"),
            role(31, "Officer"),
        )

        val e = assertFailsWith<ConfigException> { NameResolver().resolve(guild, config()) }
        assertTrue(e.message!!.contains("ambiguous"), e.message)
    }

    @Test
    fun `matching stays case-sensitive`() {
        val guild = guildWithRoles(
            role(10, "Raider"),
            role(20, "Trial"),
            role(30, "👑 Officer"),
        )

        val e = assertFailsWith<ConfigException> {
            NameResolver().resolve(guild, config(officerRoleName = "officer"))
        }
        assertTrue(e.message!!.contains("not found"), e.message)
    }
}
