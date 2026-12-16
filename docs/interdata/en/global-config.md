---
title: Global Configuration
id: global-config
order: 5
---

# Global Configuration

Edit `plugins/InterData/config.yml` and restart the server.

## Default configuration

```yaml
server-id: lobby-1
cache-seconds: 15
public-keys:
  - player/points
  - global/event.enabled
  - server/level

storage: sqlite
mysql:
  url: 'jdbc:mysql://127.0.0.1:3306/interdata?connectTimeout=3000&socketTimeout=5000'
  user: interdata
  password: ''

redis:
  enabled: false
  host: 127.0.0.1
  port: 6379
  user: ''
  password: ''
  channel: interdata:main:invalidate
```

## Settings

*   **server-id** · Assign a stable, unique ID per server. IDs and keys accept 1–128 ASCII letters, digits, underscores, dots, colons or hyphens.
*   **cache-seconds** · Local entries last 1–3,600 seconds, default 15. This does not change variable expiration.
*   **public-keys** · List each exposed `scope/key`, such as `global/event.enabled`.
*   **storage** · Choose `sqlite` or `mysql`. Create the MySQL database first, then supply a URL starting with `jdbc:mysql:` and credentials. The plugin creates `interdata_vars`.

## Multiple servers

Point all nodes at one MySQL database. For faster cache invalidation, enable `redis.enabled` with the same Redis connection and channel on all nodes. Use a separate test channel. Keep Redis disabled with SQLite.

Set a `global` key on server A and check it with `get` on B. Redis signals cache invalidation. The database holds the values.
