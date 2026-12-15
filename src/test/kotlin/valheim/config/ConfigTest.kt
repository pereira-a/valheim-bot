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
    fun `blank optional names fall back to defaults`() {
        val config = Config.fromEnv(
            mapOf(
                "GUILD_ID" to "123",
                "BOT_TOKEN" to "secret",
                "RAIDER_ROLE_NAME" to "   ",
                "TRIAL_ROLE_NAME" to "",
                "OFFICER_ROLE_NAME" to "   ",
                "COUNCIL_CATEGORY_NAME" to "",
                "ARCHIVE_CATEGORY_NAME" to "   ",
            ),
        )
        assertEquals("Raider", config.raiderRoleName)
        assertEquals("Trial", config.trialRoleName)
        assertEquals("Officer", config.officerRoleName)
        assertEquals("Council", config.councilCategoryName)
        assertEquals("Council Archive", config.archiveCategoryName)
    }

    @Test
    fun `Config defaults match fromEnv defaults`() {
        val fromEnv = Config.fromEnv(mapOf("GUILD_ID" to "123", "BOT_TOKEN" to "secret"))
        val defaults = Config(guildId = 0L, botToken = "")
        assertEquals(defaults.raiderRoleName, fromEnv.raiderRoleName)
        assertEquals(defaults.trialRoleName, fromEnv.trialRoleName)
        assertEquals(defaults.officerRoleName, fromEnv.officerRoleName)
        assertEquals(defaults.councilCategoryName, fromEnv.councilCategoryName)
        assertEquals(defaults.archiveCategoryName, fromEnv.archiveCategoryName)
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
}
