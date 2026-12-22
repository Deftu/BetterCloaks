package dev.deftu.bettercloaks.optifine

import dev.deftu.bettercloaks.BetterCloaks
import dev.deftu.bettercloaks.core.optifine.OptiFineServerId
import dev.deftu.bettercloaks.core.optifine.OptiFineSite
import dev.deftu.bettercloaks.core.source.CapeSources
import dev.deftu.bettercloaks.source.SourcedCapes
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.WindowFocusEvent
import java.net.URI
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.function.Consumer

/**
 * Runs OptiFine work on one background thread, in the order it was asked for, and hands each
 * result to its callback on the client thread.
 */
object OptiFineEditor {
    private const val KEEP_ALIVE_SECONDS = 30L
    private val REFRESH_NANOS = TimeUnit.MINUTES.toNanos(30)
    private var refreshUntil = Long.MIN_VALUE

    private val worker = ThreadPoolExecutor(1, 1, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS, LinkedBlockingQueue()) { task ->
        Thread(task, "Better Cloaks OptiFine editor").apply { isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }

    val site = OptiFineSite(
        "BetterCloaks/" + FabricLoader.getInstance().getModContainer(BetterCloaks.ID).map { it.metadata.version.friendlyString }.orElse("dev"),
    )

    /** Opens OptiFine's cape page in the browser, already logged in. */
    fun openInBrowser(onResult: (JoinResult) -> Unit) {
        worker.execute {
            val id = OptiFineServerId.next()
            val uri = GameAccount.current()?.let { loginUri(it, id) }
            val join = if (uri == null) JoinResult.NOT_ONLINE else runCatching { SessionJoin.join(id) }.getOrDefault(JoinResult.SERVICE_UNAVAILABLE)
            onClientThread {
                val opened = join != JoinResult.JOINED || uri == null || LinkOpener.open(uri)
                if (join == JoinResult.JOINED && opened) refreshUntil = System.nanoTime() + REFRESH_NANOS
                onResult(if (opened) join else JoinResult.NO_BROWSER)
            }
        }
    }

    /** Downloads the player's OptiFine cape again each time they come back from the site, where they may have changed it. */
    fun initialize() {
        EventManager.register(WindowFocusEvent.Gained::class.java, Consumer { if (System.nanoTime() < refreshUntil) refreshCape() })
    }

    private fun refreshCape() {
        val uuid = GameAccount.current()?.uuid ?: return
        submit({ SourcedCapes.forgetDownload(uuid, CapeSources.OPTIFINE) }) { SourcedCapes.refetch(uuid, CapeSources.OPTIFINE) }
    }

    /** Runs [task] on the editor thread and passes its result to [onResult] on the client thread, or null when it threw. */
    fun <T> submit(task: () -> T?, onResult: (T?) -> Unit) {
        worker.execute {
            val result = runCatching(task).getOrNull()
            onClientThread { onResult(result) }
        }
    }

    /** Null when the account can't log in to OptiFine: offline, or a name OptiFine's page rejects. */
    private fun loginUri(account: GameAccount, id: String): URI? {
        if (!account.online) return null
        return try {
            site.loginUri(account.uuid, account.name, id)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun onClientThread(task: Runnable) {
        //? if >=1.21 {
        Minecraft.getInstance().execute(task)
        //?} else {
        /*Minecraft.getInstance().submit(task)
        *///?}
    }
}
