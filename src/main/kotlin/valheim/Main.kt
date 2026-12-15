package valheim

import valheim.config.Config
import valheim.config.ConfigException
import valheim.config.NameResolver
import valheim.council.ActionExecutor
import valheim.discord.JdaDiscordGateway
import valheim.discord.ReconcileTriggerListener
import valheim.discord.StateReader
import valheim.runtime.DailyTimer
import valheim.runtime.ReconcileLoop
import valheim.runtime.ReconcileQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import net.dv8tion.jda.api.JDABuilder
import net.dv8tion.jda.api.requests.GatewayIntent
import net.dv8tion.jda.api.utils.ChunkingFilter
import net.dv8tion.jda.api.utils.MemberCachePolicy
import org.slf4j.LoggerFactory
import java.time.LocalDate

fun main() {
    val log = LoggerFactory.getLogger("bot.Main")

    val config = Config.fromEnv()
    log.info("Starting; guild id {}, roster roles '{}'/'{}'/'{}'",
        config.guildId, config.raiderRoleName, config.trialRoleName, config.officerRoleName)

    val jda = JDABuilder.createDefault(config.botToken)
        .enableIntents(GatewayIntent.GUILD_MEMBERS)
        .setMemberCachePolicy(MemberCachePolicy.ALL)
        .setChunkingFilter(ChunkingFilter.ALL)
        .build()
        .awaitReady()

    val guild = jda.getGuildById(config.guildId)
        ?: throw ConfigException("Guild ${config.guildId} not found; is the bot a member?")

    // The roster is only trustworthy once the member cache is fully chunked.
    guild.loadMembers().get()
    log.info("Member cache loaded for guild {}", guild.name)

    val resolved = NameResolver().resolve(guild, config)
    log.info(
        "Resolved roles {} / {} / {} and categories {} / {}",
        resolved.raiderRoleId, resolved.trialRoleId, resolved.officerRoleId,
        resolved.councilCategoryId, resolved.archiveCategoryId,
    )

    val gateway = JdaDiscordGateway(guild)
    val reader = StateReader(guild, resolved)
    val executor = ActionExecutor(gateway, resolved.councilCategoryId, resolved.archiveCategoryId)
    val queue = ReconcileQueue()
    val loop = ReconcileLoop(queue, reader, executor) { LocalDate.now() }

    jda.addEventListener(ReconcileTriggerListener(queue, resolved))

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    scope.launch { loop.runForever() }
    DailyTimer(queue, scope).start()

    // Startup reconcile: catch role changes made while the bot was offline.
    queue.request()
    log.info("Reconcile loop running")

    jda.awaitShutdown()
}
