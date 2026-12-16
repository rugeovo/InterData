package github.rugeovo.interdata

import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.SQLException

internal data class SqlConfig(val url: String, val user: String = "", val password: String = "") {
    val mysql = url.startsWith("jdbc:mysql:")
}

/** One connection per worker. No automatic write retry after a lost acknowledgement. */
internal class Database(private val config: SqlConfig) : AutoCloseable {
    private var connection: Connection? = null

    private fun open(): Connection {
        val mysql = config.mysql
        Class.forName(if (mysql) "com.mysql.cj.jdbc.Driver" else "org.sqlite.JDBC")
        val db = if (mysql) DriverManager.getConnection(config.url, config.user, config.password)
                 else DriverManager.getConnection(config.url)
        try {
            db.createStatement().use {
                if (!mysql) it.execute("PRAGMA busy_timeout=5000")
                val options = if (mysql) " ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin" else ""
                val index = if (mysql) ", INDEX expiry_idx (expires)" else ""
                it.execute("""CREATE TABLE IF NOT EXISTS interdata_vars (
                    owner_id VARCHAR(140) NOT NULL, var_key VARCHAR(128) NOT NULL,
                    kind VARCHAR(24) NOT NULL, payload MEDIUMTEXT NOT NULL, expires BIGINT NOT NULL,
                    PRIMARY KEY (owner_id, var_key)$index
                )$options""")
                if (!mysql) it.execute("CREATE INDEX IF NOT EXISTS expiry_idx ON interdata_vars(expires)")
            }
            return db
        } catch (e: Exception) {
            db.close()
            throw e
        }
    }

    private fun <T> useDb(block: (Connection) -> T): T {
        try {
            val db = connection?.takeIf { it.isValid(2) } ?: run {
                close()
                open().also { connection = it }
            }
            return block(db)
        } catch (e: SQLException) {
            runCatching { close() }.exceptionOrNull()?.let(e::addSuppressed)
            throw e
        }
    }

    private fun PreparedStatement.bind(key: Key) {
        setString(1, key.owner)
        setString(2, key.name)
    }

    private fun select(db: Connection, key: Key): Stored? {
        db.prepareStatement("SELECT kind,payload,expires FROM interdata_vars WHERE owner_id=? AND var_key=?").use {
            it.bind(key)
            it.executeQuery().use { rs ->
                if (!rs.next() || rs.getString(1).isEmpty()) return null
                return Stored(rs.getString(1), rs.getString(2), rs.getLong(3))
            }
        }
    }

    fun read(key: Key) = useDb { select(it, key) }

    fun keys(owner: String) = useDb { db ->
        db.prepareStatement("SELECT var_key FROM interdata_vars WHERE owner_id=? AND (expires=0 OR expires>?) ORDER BY var_key LIMIT 100").use {
            it.setString(1, owner)
            it.setLong(2, System.currentTimeMillis())
            it.executeQuery().use { rows -> buildList { while (rows.next()) add(rows.getString(1)) } }
        }
    }

    fun clean() = useDb { db ->
        val sql = if (config.mysql) "DELETE FROM interdata_vars WHERE expires>0 AND expires<=? LIMIT 500"
            else "DELETE FROM interdata_vars WHERE rowid IN (SELECT rowid FROM interdata_vars WHERE expires>0 AND expires<=? LIMIT 500)"
        db.prepareStatement(sql).use {
            it.setLong(1, System.currentTimeMillis())
            it.executeUpdate()
        }
    }

    fun change(key: Key, transform: (Stored?, Long) -> Stored?): Change = useDb { db ->
        db.autoCommit = false
        try {
            // Lock before reading, including on the first write to an absent key.
            val conflict = if (config.mysql) "ON DUPLICATE KEY UPDATE var_key=var_key"
                           else "ON CONFLICT(owner_id,var_key) DO NOTHING"
            db.prepareStatement("INSERT INTO interdata_vars (owner_id,var_key,kind,payload,expires) VALUES (?,?,'','',0) $conflict").use {
                it.bind(key)
                it.executeUpdate()
            }
            val row = select(db, key)
            val now = System.currentTimeMillis()
            val old = row?.takeIf { it.live(now) }
            val next = transform(old, now)
            if (next == null) {
                db.prepareStatement("DELETE FROM interdata_vars WHERE owner_id=? AND var_key=?").use {
                    it.bind(key)
                    it.executeUpdate()
                }
            } else if (next != row) {
                db.prepareStatement("UPDATE interdata_vars SET kind=?,payload=?,expires=? WHERE owner_id=? AND var_key=?").use {
                    it.setString(1, next.type)
                    it.setString(2, next.body)
                    it.setLong(3, next.expires)
                    it.setString(4, key.owner)
                    it.setString(5, key.name)
                    it.executeUpdate()
                }
            }
            db.commit()
            Change(old, next)
        } catch (e: Throwable) {
            try {
                db.rollback()
            } catch (rollback: SQLException) {
                e.addSuppressed(rollback)
                runCatching { close() }.exceptionOrNull()?.let(e::addSuppressed)
            }
            throw e
        } finally {
            if (connection === db) db.autoCommit = true
        }
    }

    override fun close() {
        val db = connection
        connection = null
        db?.close()
    }
}

internal data class Change(val old: Stored?, val next: Stored?)
