package github.rugeovo.interdata

import org.bukkit.Bukkit
import taboolib.common.platform.Plugin
import taboolib.common.platform.command.simpleCommand
import taboolib.common.platform.function.getDataFolder
import taboolib.common.platform.function.info
import taboolib.common.platform.function.submit
import taboolib.module.configuration.Config
import taboolib.module.configuration.Configuration
import taboolib.platform.util.bukkitPlugin
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicLong

object InterData : Plugin() {
    @Config("config.yml")
    lateinit var config: Configuration
        private set

    @Volatile private var active: Store? = null
    private var unregister: Runnable? = null
    private lateinit var serverId: String
    internal var exposed = emptySet<String>()
        private set
    internal lateinit var main: Executor
        private set

    @JvmStatic fun player(uuid: UUID) = variables("player:$uuid")
    @JvmStatic fun global() = variables("global")
    @JvmStatic fun server() = variables("server:$serverId")

    private fun variables(owner: String) = Variables(checkNotNull(active) { "InterData 未启用" }, owner)

    internal fun scope(scope: String, uuid: UUID?): Variables = when (scope) {
        "player" -> player(requireNotNull(uuid) { "需要玩家 UUID 或在线玩家名" })
        "global" -> global()
        "server" -> server()
        else -> error("作用域应为 player、global 或 server")
    }

    override fun onEnable() {
        val plugin = bukkitPlugin
        val logger = plugin.logger
        val last = AtomicLong()
        val warn: (String) -> Unit = { message ->
            val now = System.currentTimeMillis()
            val previous = last.get()
            if (now - previous >= 10000 && last.compareAndSet(previous, now)) logger.warning(message)
        }
        main = Executor { task ->
            if (Bukkit.isPrimaryThread()) task.run()
            else Bukkit.getScheduler().runTask(plugin, task)
        }
        fun text(path: String) = config.getString(path) ?: error("缺少配置 $path")
        serverId = text("server-id")
        require(Key.valid.matches(serverId)) { "server-id 不合法" }
        exposed = config.getStringList("public-keys").toSet()
        val sql = when (text("storage")) {
            "sqlite" -> SqlConfig("jdbc:sqlite:" + getDataFolder().resolve("data.db").absolutePath)
            "mysql" -> SqlConfig(text("mysql.url"), text("mysql.user"), text("mysql.password")).also { require(it.mysql) }
            else -> error("storage 应为 sqlite 或 mysql")
        }
        val bus = if (config.getBoolean("redis.enabled")) RedisBus(RedisConfig(
            text("redis.host"), config.getInt("redis.port"), text("redis.user"),
            text("redis.password"), text("redis.channel")
        ), warn) else null
        val store = Store(sql, bus, config.getInt("cache-seconds"), main, warn)
        active = store
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            val hook = DataPlaceholder(plugin.description.version)
            if (hook.register()) unregister = Runnable { hook.unregister() }
            else logger.warning("PlaceholderAPI 注册失败")
        }
        fun cleanup() {
            store.clean().whenComplete { _, error ->
                if (error != null) warn("数据库初始化或清理失败：${error.cause?.message}")
            }
        }
        cleanup()
        submit(delay = 1200, period = 1200) { cleanup() }
        simpleCommand("idata", aliases = listOf("interdata"), permission = "interdata.admin") { sender, args ->
            if (sender.hasPermission("interdata.admin")) handleCommand(sender, args)
        }
        info("InterData enabled (server=$serverId, redis=${bus != null})")
    }

    override fun onDisable() {
        runCatching { unregister?.run() }.exceptionOrNull()?.printStackTrace()
        unregister = null
        val store = active
        active = null
        store?.close()
    }
}
