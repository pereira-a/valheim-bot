package valheim.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ConfigTest {

    @Test
    fun `reads guild id and token with default names`() {
        val config = Config.fromEnv(mapOf("GUILD_ID" to "123", "BOT_TOKEN" to "secret"))
        assertEquals(123L, config.guildId)
        assertEquals("secret", config.botToken)
        assertEquals("Raider", config.raiderRoleName)
        assertEquals("Trial", config.trialRoleName)
        assertEquals("Officer", config.officerRoleName)
        assertEquals("Council", config.councilCategoryName)
        assertEquals("Council Archive", config.archiveCategoryName)
    }

    @Test
    fun `reads custom names`() {
        val config = Config.fromEnv(
            mapOf(
                "GUILD_ID" to "123",
                "BOT_TOKEN" to "secret",
                "RAIDER_ROLE_NAME" to "Core Raider",
                "TRIAL_ROLE_NAME" to "Initiate",
                "OFFICER_ROLE_NAME" to "Leader",
                "COUNCIL_CATEGORY_NAME" to "Chambers",
                "ARCHIVE_CATEGORY_NAME" to "Chambers Archive",
            ),
        )
        assertEquals("Core Raider", config.raiderRoleName)
        assertEquals("Initiate", config.trialRoleName)
        assertEquals("Leader", config.officerRoleName)
        assertEquals("Chambers", config.councilCategoryName)
        assertEquals("Chambers Archive", config.archiveCategoryName)
    }

    @Test
    fun `missing guild id stops the bot`() {
        val e = assertFailsWith<ConfigException> { Config.fromEnv(mapOf("BOT_TOKEN" to "secret")) }
        assertTrue(e.message!!.contains("GUILD_ID"))
    }

    @Test
    fun `non-numeric guild id stops the bot`() {
        val e = assertFailsWith<ConfigException> {
            Config.fromEnv(mapOf("GUILD_ID" to "not-a-number", "BOT_TOKEN" to "secret"))
        }
        assertTrue(e.message!!.contains("GUILD_ID"))
    }

    @Test
    fun `missing bot token stops the bot`() {
        val e = assertFailsWith<ConfigException> { Config.fromEnv(mapOf("GUILD_ID" to "123")) }
        assertTrue(e.message!!.contains("BOT_TOKEN"))
    }

    @Test
    fun `blank bot token stops the bot`() {
        val e = assertFailsWith<ConfigException> {
            Config.fromEnv(mapOf("GUILD_ID" to "123", "BOT_TOKEN" to "   "))
        }
        assertTrue(e.message!!.contains("BOT_TOKEN"))
    }

    @Test
    fun `role names containing emojis are kept verbatim`() {
        val config = Config.fromEnv(
            mapOf(
                "GUILD_ID" to "123",
                "BOT_TOKEN" to "secret",
                "RAIDER_ROLE_NAME" to "\u2694\uFE0F Raider",
                "TRIAL_ROLE_NAME" to "\uD83C\uDF31 Trial",
                "OFFICER_ROLE_NAME" to "\uD83D\uDC51 Officer",
            ),
        )
        assertEquals("\u2694\uFE0F Raider", config.raiderRoleName)
        assertEquals("\uD83C\uDF31 Trial", config.trialRoleName)
        assertEquals("\uD83D\uDC51 Officer", config.officerRoleName)
    }

    /** The documented defaults (.env.example) must be what the code really defaults to. */
    @Test
    fun `defaults match the ones documented in env example`() {
        val documented = java.io.File(".env.example").readLines()
            .filter { it.matches(Regex("""[A-Z_]+_(ROLE|CATEGORY)_NAME=.*""")) }
            .associate { it.substringBefore('=') to it.substringAfter('=') }
        val config = Config.fromEnv(mapOf("GUILD_ID" to "1", "BOT_TOKEN" to "x"))
        assertEquals(5, documented.size)
        assertEquals(documented[Config.RAIDER_ROLE_NAME], config.raiderRoleName)
        assertEquals(documented[Config.TRIAL_ROLE_NAME], config.trialRoleName)
        assertEquals(documented[Config.OFFICER_ROLE_NAME], config.officerRoleName)
        assertEquals(documented[Config.COUNCIL_CATEGORY_NAME], config.councilCategoryName)
        assertEquals(documented[Config.ARCHIVE_CATEGORY_NAME], config.archiveCategoryName)
    }
}
