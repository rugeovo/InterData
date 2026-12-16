---
title: Update Log
id: update-log
order: -1
---

# Update Log

## 1.0-SNAPSHOT

*   Commands, Kether and the Java API can read and write player, global and server variables.
*   Variables support expiration, atomic numeric updates and single-item list appends.
*   PlaceholderAPI exposes only listed keys. Redis can invalidate cached values on other servers.

### Before upgrading

Back up `config.yml` and the active database. Keep each `server-id` to retain access to its server variables. Changing storage requires a separate data migration.
