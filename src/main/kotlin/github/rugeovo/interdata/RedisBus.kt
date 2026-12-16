package github.rugeovo.interdata

import redis.clients.jedis.Jedis
import redis.clients.jedis.JedisPubSub
import taboolib.common.env.RuntimeDependencies
import taboolib.common.env.RuntimeDependency
import java.util.UUID
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

internal data class RedisConfig(
    val host: String, val port: Int, val user: String, val password: String, val channel: String
)

@RuntimeDependencies(
    RuntimeDependency("!redis.clients:jedis:4.2.3", test = "!redis.clients.jedis.Jedis", transitive = false),
    RuntimeDependency("!org.apache.commons:commons-pool2:2.11.1", test = "!org.apache.commons.pool2.ObjectPool", transitive = false)
)
internal class RedisBus(private val config: RedisConfig, private val warn: (String) -> Unit) : InvalidationBus {
    private val origin = UUID.randomUUID().toString()
    private val outbound = worker("publish", 1024)
    @Volatile private var running = true
    @Volatile private var listener: Jedis? = null
    private var publisher: Jedis? = null
    private lateinit var subscriber: Thread

    private fun connect(): Jedis {
        val client = Jedis(config.host, config.port, 1500)
        try {
            client.connect()
            if (config.user.isNotEmpty()) client.auth(config.user, config.password)
            else if (config.password.isNotEmpty()) client.auth(config.password)
            return client
        } catch (e: Exception) {
            client.close()
            throw e
        }
    }

    override fun start(invalidate: (Key?) -> Unit) {
        subscriber = thread(name = "InterData-subscribe", isDaemon = true) {
            while (running) {
                try {
                    connect().use { client ->
                        listener = client
                        if (!running) return@thread
                        client.subscribe(object : JedisPubSub() {
                            override fun onSubscribe(channel: String, count: Int) = invalidate(null)
                            override fun onMessage(channel: String, message: String) {
                                if (message.length > 320) return
                                val parts = message.split('|')
                                if (parts.size == 3 && parts[0] != origin && Key.valid.matches(parts[2])) {
                                    invalidate(Key(parts[1], parts[2]))
                                }
                            }
                        }, config.channel)
                    }
                } catch (e: Exception) {
                    if (running) warn("Redis 订阅中断，将重连：${e.javaClass.simpleName}")
                } finally {
                    listener = null
                }
                if (running) try { Thread.sleep(2000) } catch (_: InterruptedException) { break }
            }
        }
    }

    override fun publish(key: Key) {
        try {
            outbound.execute {
                try {
                    val client = publisher ?: connect().also { publisher = it }
                    client.publish(config.channel, "$origin|${key.owner}|${key.name}")
                } catch (e: Exception) {
                    runCatching { publisher?.close() }.exceptionOrNull()?.let(e::addSuppressed)
                    publisher = null
                    warn("Redis 通知失败，缓存将自然过期：${e.javaClass.simpleName}")
                }
            }
        } catch (_: RejectedExecutionException) {
            warn("Redis 通知队列已满，缓存将自然过期")
        }
    }

    override fun close() {
        running = false
        subscriber.interrupt()
        runCatching { listener?.disconnect() }.exceptionOrNull()?.let { warn("Redis 关闭失败：${it.javaClass.simpleName}") }
        outbound.shutdownNow()
        outbound.awaitTermination(2, TimeUnit.SECONDS)
        publisher?.close()
        subscriber.join(2000)
    }
}
