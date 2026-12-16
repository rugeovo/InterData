---
title: API
id: api
order: 10
---

# API

Include Paper API and TabooLib `io.izzel.taboolib:common-platform-api:6.5.0-3d05d45` on the compile classpath for the player and plugin base classes. Use the InterData JAR as a `compileOnly` dependency and declare InterData in your plugin descriptor.

## Java example

```java
import github.rugeovo.interdata.InterData;
import github.rugeovo.interdata.Variables;
import org.bukkit.entity.Player;

class Points {
    static void show(Player player) {
        Variables data = InterData.player(player.getUniqueId());
        data.done(data.get("points"), (value, error) -> {
            if (!player.isOnline()) return;
            if (error != null) {
                player.sendMessage("Read failed");
                return;
            }
            player.sendMessage("Points: " + (value == null ? 0 : value));
        });
    }
}
```

`InterData.global()` and `InterData.server()` expose the same interface. `peek(key, fallback)` is synchronous. The following methods return a `CompletableFuture`.

| Method | Result on completion |
| --- | --- |
| `get(key)` / `exists(key)` / `ttl(key)` | Value or null / existence / remaining seconds or status |
| `set(key, type, text[, ttl])` / `create(key, type, text[, ttl])` | New value / whether created |
| `add(key, amount)` / `sub(key, amount)` | Updated number, with the amount supplied as text |
| `append(key, item)` | Entire list as JSON text |
| `remove(key)` / `list()` | Whether removed / first 100 live keys |

Invalid names may throw immediately. Use `done(future, callback)` to handle results or errors on the server thread. Direct future callbacks have no such thread guarantee.
