---
title: Features
id: features
order: 2
---

# Features

## Who owns a variable?

| Scope | Owner | Example |
| --- | --- | --- |
| `player` | Player UUID, retained across name changes if the UUID stays the same | `/idata get player Steve points` |
| `global` | All servers using the same database | `/idata get global event.enabled` |
| `server` | Current `server-id` | `/idata get server level` |

The same key can exist in different scopes. With separate SQLite files, each server has its own `global` values.

## Limiting a claim

```text
/idata create player Steve gift.vip boolean true --ttl 1d
```

The first creation returns `true`. Further attempts return `false` for 24 hours from creation, even across midnight.

> **Tip** · Grant the reward only on success. Creating the key and delivering an external reward are separate steps. Reconcile failed deliveries before compensating players.
