package github.rugeovo.interdata

import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import taboolib.common.platform.ProxyCommandSender
import taboolib.common.platform.ProxyPlayer
import taboolib.library.kether.ParsedAction
import taboolib.module.kether.*
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import java.util.UUID
import java.util.concurrent.CompletableFuture

private val typed = setOf("set", "create")
private val withValue = typed + setOf("add", "sub", "append")
private val operations = withValue + setOf("get", "peek", "exists", "ttl", "remove")

private fun Variables.perform(op: String, name: String, type: String?, input: String?, ttl: String?): CompletableFuture<*> {
    fun value() = requireNotNull(input) { "缺少值" }
    return when (op) {
        "get" -> get(name)
        "peek" -> CompletableFuture.completedFuture(peek(name, ""))
        "exists" -> exists(name)
        "ttl" -> ttl(name)
        "remove" -> remove(name)
        "add" -> add(name, value())
        "sub" -> sub(name, value())
        "append" -> append(name, value())
        "set" -> set(name, requireNotNull(type), value(), ttl)
        "create" -> create(name, requireNotNull(type), value(), ttl)
        "list" -> list()
        else -> error("未知操作")
    }
}

class ActionData(
    private val op: String,
    private val scope: String,
    private val key: String = "",
    private val type: String? = null,
    private val input: ParsedAction<*>? = null,
    private val ttl: String? = null
) : ScriptAction<Any?>() {
    override fun run(frame: ScriptFrame): CompletableFuture<Any?> {
        val data = InterData.scope(scope, (frame.script().sender as? ProxyPlayer)?.uniqueId)
        if (op == "api") return CompletableFuture.completedFuture(data)
        if (op == "peek") return CompletableFuture.completedFuture(data.peek(key, ""))
        val value = if (input == null) CompletableFuture.completedFuture(null) else frame.run(input)
        return value.thenCompose { raw ->
            val result = CompletableFuture<Any?>()
            data.done(data.perform(op, key, type, raw?.toString(), ttl)) { output, error ->
                if (error == null) result.complete(output) else result.completeExceptionally(error)
            }
            result
        }
    }

    companion object {
        @KetherParser(["idata-api"])
        fun api() = scriptParser { ActionData("api", it.nextToken()) }

        @KetherParser(["idata"])
        fun parser() = scriptParser { reader ->
            val op = reader.nextToken()
            require(op in operations) { "未知操作 $op" }
            val scope = reader.nextToken()
            val key = reader.nextToken()
            val type = if (op in typed) reader.nextToken() else null
            val input = if (op in withValue) reader.nextParsedAction() else null
            var ttl: String? = null
            if (op in typed) {
                reader.mark()
                if (reader.hasNext() && reader.nextToken() == "ttl") ttl = reader.nextToken()
                else reader.reset()
            }
            ActionData(op, scope, key, type, input, ttl)
        }
    }
}

private const val usage = "/idata <get|set|create|exists|ttl|add|sub|append|remove|list> <player 玩家名或UUID|global|server> [键] [类型] [值] [--ttl 1d]"

internal fun handleCommand(sender: ProxyCommandSender, args: Array<String>) {
    try {
        val tokens = args.toMutableList()
        fun next() = tokens.removeFirstOrNull() ?: error(usage)
        val op = next()
        require(op in operations || op == "list") { usage }
        val scope = next()
        val uuid = if (scope == "player") {
            val id = next()
            Bukkit.getPlayerExact(id)?.uniqueId ?: runCatching { UUID.fromString(id) }
                .getOrNull()?.takeIf { it.toString().equals(id, true) }
        } else null
        val data = InterData.scope(scope, uuid)
        val name = if (op == "list") "" else next()
        val type = if (op in typed) next() else null
        val ttl = if (op in typed && tokens.size >= 3 && tokens[tokens.lastIndex - 1] == "--ttl") {
            tokens.removeAt(tokens.lastIndex - 1)
            tokens.removeAt(tokens.lastIndex)
        } else null
        require((op in withValue) == tokens.isNotEmpty()) { usage }
        data.done(data.perform(op, name, type, tokens.joinToString(" "), ttl)) { value, error ->
            val message = when (error) {
                null -> value?.toString() ?: "不存在"
                is java.sql.SQLException -> "数据库操作失败 (${error.sqlState})"
                else -> "操作失败：${error.message}"
            }
            sender.sendMessage("[InterData] " + message.take(2048))
        }
    } catch (e: Exception) {
        sender.sendMessage("[InterData] ${e.message}")
    }
}

class DataPlaceholder(private val pluginVersion: String) : PlaceholderExpansion() {
    override fun getIdentifier() = "interdata"
    override fun getAuthor() = "ruge"
    override fun getVersion() = pluginVersion
    override fun persist() = true
    override fun onRequest(player: OfflinePlayer?, args: String): String {
        val scope = args.substringBefore('_')
        val key = args.substringAfter('_', "").substringBefore('|')
        val fallback = args.substringAfter('|', "")
        if ("$scope/$key" !in InterData.exposed) return fallback
        return runCatching { InterData.scope(scope, player?.uniqueId).peek(key, fallback).toString() }.getOrDefault(fallback)
    }
}
