package github.rugeovo.interdata

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory
import java.io.File
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class StoreTest {
    @TempDir lateinit var folder: File
    private val sql get() = SqlConfig("jdbc:sqlite:" + folder.resolve("db.sqlite"))
    private fun local() = Store(sql, null, 15, { it.run() }, ::println)

    @Test fun persistenceAndScopes() {
        val owners = listOf("global", "server:a", "server:b", "player:" + UUID.randomUUID())
        local().use { store ->
            owners.forEach { Variables(store, it).set("x", "string", it).join() }
        }
        local().use { store ->
            owners.forEach {
                val vars = Variables(store, it)
                assertEquals(it, vars.get("x").join())
                assertEquals(it, vars.peek("x", null))
                assertNull(vars.get("X").join())
                assertEquals(listOf("x"), vars.list().join())
            }
        }
    }

    @Test fun listsAndRollback() {
        local().use { store ->
            val d = Variables(store, "global")
            d.set("scores", "list<integer>", "[]").join()
            d.append("scores", "2").join()
            assertThrows(CompletionException::class.java) { d.append("scores", "2.5").join() }
            assertThrows(CompletionException::class.java) { d.set("scores", "list<integer>", """[2,"3"]""").join() }
            assertEquals("[2]", d.get("scores").join())
            val item = """{"name":"礼物","items":[1,true,null,{"k":false}]}"""
            d.set("rewards", "list<json>", "[$item]").join()
            assertEquals("[$item,$item]", d.append("rewards", item).join())
            assertThrows(CompletionException::class.java) { d.append("rewards", "1").join() }
            assertThrows(CompletionException::class.java) { d.set("bad", "json", "{x:1}").join() }
            assertFalse(d.exists("bad").join())
            assertEquals("001", d.set("str", "string", "001").join())
            assertEquals(false, d.set("flag", "boolean", "false").join())
            assertEquals(1.5, d.set("dec", "double", "1.50").join())
            assertEquals(1.25, d.sub("dec", "0.25").join())
            d.set("max", "integer", Long.MAX_VALUE.toString()).join()
            assertThrows(CompletionException::class.java) { d.add("max", "1").join() }
            assertEquals(Long.MAX_VALUE, d.get("max").join())
            assertThrows(CompletionException::class.java) { d.set("big", "string", "大".repeat(24000)).join() }
        }
    }

    @Test fun expiry() {
        local().use { store ->
            val d = Variables(store, "global")
            assertEquals(-2L, d.ttl("gift").join())
            assertTrue(d.create("gift", "integer", "0", "1s").join())
            d.add("gift", "1").join()
            assertEquals(1L, d.ttl("gift").join())
            Thread.sleep(1050)
            assertNull(d.peek("gift", null))
            assertTrue(d.create("gift", "boolean", "true").join())
            assertEquals(-1L, d.ttl("gift").join())
            assertTrue(d.remove("gift").join())
            assertFalse(d.remove("gift").join())
        }
    }

    private fun compete(a: Variables, b: Variables) {
        val clients = List(80) { if (it % 2 == 0) a else b }
        assertEquals(1, clients.map { it.create("first", "boolean", "true") }.count { it.join() })
        clients.map { it.add("points", "1") }.forEach { it.join() }
        assertEquals(80L, a.get("points").join())
    }

    @Test fun concurrentStores() {
        local().use { a ->
            a.clean().join()
            local().use { b -> compete(Variables(a, "global"), Variables(b, "global")) }
        }
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named = "INTERDATA_TEST_MYSQL", matches = ".+")
    fun mysqlAndRedis() {
        val config = SqlConfig(System.getenv("INTERDATA_TEST_MYSQL"),
            System.getenv("INTERDATA_TEST_USER") ?: "root", System.getenv("INTERDATA_TEST_PASS") ?: "")
        val owner = "server:test-" + UUID.randomUUID()
        val redis = RedisConfig("127.0.0.1", System.getenv("INTERDATA_TEST_REDIS_PORT").toInt(), "", "", owner)
        fun node(port: Int = redis.port) =
            Store(config, RedisBus(redis.copy(port = port), ::println), 60, { it.run() }, ::println)
        node().use { a ->
            a.clean().join()
            node().use { b ->
                val left = Variables(a, owner)
                val right = Variables(b, owner)
                compete(left, right)
                left.set("display", "integer", "42").join()
                Thread.sleep(500)
                assertEquals(42L, right.get("display").join())
                assertEquals(42L, right.peek("display", null))
                left.add("display", "1").join()
                val limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
                while (right.peek("display", null) == 42L && System.nanoTime() < limit) Thread.sleep(20)
                assertNotEquals(42L, right.peek("display", null))
                assertEquals(43L, right.get("display").join())
                node(1).use { disconnected ->
                    assertEquals(44L, Variables(disconnected, owner).add("display", "1").join())
                    assertEquals(44L, right.get("display").join())
                }
                left.list().join().forEach { left.remove(it).join() }
            }
        }
    }

    class Menu(private val d: Variables) {
        fun runKether(source: String): Variables {
            check(source == "idata-api player")
            return d
        }
    }

    @Test fun nashorn() {
        val main = Executors.newSingleThreadExecutor()
        try {
            Store(sql, null, 15, main, ::println).use { store ->
                val d = Variables(store, "player:test")
                val engine = NashornScriptEngineFactory().scriptEngine
                val result = CompletableFuture<Any>()
                val functions = File("examples/functions/InterData.yml").readText().substringAfter("functions: |-")
                main.submit {
                    engine.put("menu", Menu(d))
                    engine.put("result", result)
                    engine.eval(functions + """
                        var utils = {idata:idata};
                        var d = utils.idata();
                        d.done(d.set("rewards","list<json>",JSON.stringify([{id:"vip"}])), function(x,e){
                            if(e != null) return result.completeExceptionally(e);
                            d.done(d.add("points",10),function(v,err){
                                if(err != null) return result.completeExceptionally(err);
                                result.complete(JSON.parse(d.peek("rewards","[]"))[0].id + ":" + v);
                            });
                        });
                    """)
                }.get()
                assertEquals("vip:10", result.get(5, TimeUnit.SECONDS))
            }
        } finally {
            main.shutdownNow()
        }
    }
}
