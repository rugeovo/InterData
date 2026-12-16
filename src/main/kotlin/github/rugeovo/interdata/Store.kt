package github.rugeovo.interdata

import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal interface InvalidationBus : AutoCloseable {
    fun start(invalidate: (Key?) -> Unit)
    fun publish(key: Key)
}

internal fun worker(name: String, capacity: Int) = ThreadPoolExecutor(
    1, 1, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(capacity),
    java.util.concurrent.ThreadFactory { task -> Thread(task, "InterData-$name").apply { isDaemon = true } }
)

internal class Store(
    config: SqlConfig,
    private val bus: InvalidationBus?,
    private val cacheSeconds: Int,
    val main: Executor,
    private val warn: (String) -> Unit
) : AutoCloseable {
    private val db = Database(config)
    private val queue = worker("SQL", 2048)
    private data class Entry(val value: Stored?, val deadline: Long)
    private val cache = object : LinkedHashMap<Key, Entry>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Entry>?) = size > 4096
    }
    private val pending = ConcurrentHashMap.newKeySet<Key>()

    init {
        require(cacheSeconds in 1..3600)
        require(bus == null || config.mysql) { "跨服 Redis 需要共享 MySQL" }
        bus?.start { key ->
            task { synchronized(cache) { if (key == null) cache.clear() else cache.remove(key) } }
        }
    }

    private fun <T> task(block: () -> T): CompletableFuture<T> = try {
        CompletableFuture.supplyAsync(block, queue)
    } catch (e: RejectedExecutionException) {
        CompletableFuture<T>().apply { completeExceptionally(e) }
    }

    private fun put(key: Key, value: Stored?) {
        val entry = Entry(value, System.nanoTime() + TimeUnit.SECONDS.toNanos(cacheSeconds.toLong()))
        synchronized(cache) { cache[key] = entry }
    }

    fun cached(key: Key): Stored? {
        val entry = synchronized(cache) { cache[key] }
        if (entry != null && System.nanoTime() - entry.deadline < 0) {
            return entry.value?.takeIf { it.live(System.currentTimeMillis()) }
        }
        if (pending.add(key)) read(key).whenComplete { _, error ->
            pending.remove(key)
            if (error != null) warn("缓存加载失败：${error.cause?.javaClass?.simpleName}")
        }
        return null
    }

    fun read(key: Key) = task {
        val row = db.read(key)?.takeIf { it.live(System.currentTimeMillis()) }
        put(key, row)
        row
    }

    fun change(key: Key, transform: (Stored?, Long) -> Stored?) = task {
        val change = db.change(key, transform)
        put(key, change.next)
        if (change.next != change.old) bus?.publish(key)
        change
    }

    fun keys(owner: String) = task { db.keys(owner) }
    fun clean() = task { db.clean() }

    override fun close() {
        queue.shutdown()
        if (queue.awaitTermination(5, TimeUnit.SECONDS)) {
            bus?.close()
            db.close()
        } else {
            warn("SQL 队列仍在处理，后台排空后释放连接")
            kotlin.concurrent.thread(isDaemon = true, name = "InterData-shutdown") {
                queue.awaitTermination(Long.MAX_VALUE, TimeUnit.SECONDS)
                bus?.close()
                db.close()
            }
        }
    }
}

/** Java/Nashorn facade. Never block a Bukkit thread on the returned futures. */
class Variables internal constructor(private val store: Store, private val owner: String) {
    private fun key(name: String) = Key(owner, name)

    fun peek(name: String, fallback: Any?): Any? = store.cached(key(name))?.value() ?: fallback

    fun get(name: String): CompletableFuture<Any?> = store.read(key(name)).thenApply { it?.value() }
    fun exists(name: String) = store.read(key(name)).thenApply { it != null }
    fun ttl(name: String) = store.read(key(name)).thenApply {
        val now = System.currentTimeMillis()
        it?.takeIf { row -> row.live(now) }?.ttl(now) ?: -2L
    }
    fun list() = store.keys(owner)

    @JvmOverloads
    fun set(name: String, type: String, raw: String, ttl: String? = null) =
        write(name, type, raw, ttl, false).thenApply { it.next!!.value() }

    @JvmOverloads
    fun create(name: String, type: String, raw: String, ttl: String? = null) =
        write(name, type, raw, ttl, true).thenApply { it.old == null }

    private fun write(name: String, type: String, raw: String, ttl: String?, create: Boolean) =
        store.change(key(name)) { old, now ->
            if (create && old != null) old else Stored.of(type, raw).copy(
                expires = if (ttl == null) 0 else Math.addExact(now, duration(ttl))
            )
        }

    fun add(name: String, amount: String) = adjust(name, amount, false)
    fun sub(name: String, amount: String) = adjust(name, amount, true)
    private fun adjust(name: String, amount: String, subtract: Boolean) =
        store.change(key(name)) { old, _ -> Stored.adjust(old, amount, subtract) }.thenApply { it.next!!.value() }

    fun append(name: String, item: String) = store.change(key(name)) { old, _ ->
        requireNotNull(old) { "列表不存在" }.append(item)
    }.thenApply { it.next!!.body }

    fun remove(name: String) = store.change(key(name)) { _, _ -> null }.thenApply { it.old != null }

    fun done(future: CompletableFuture<*>, callback: java.util.function.BiConsumer<Any?, Throwable?>) {
        future.handleAsync({ result, error ->
            val cause = if (error is java.util.concurrent.CompletionException) error.cause ?: error else error
            callback.accept(result, cause)
        }, store.main).exceptionally { it.printStackTrace() }
    }
}
