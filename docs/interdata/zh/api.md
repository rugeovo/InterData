---
title: API
id: api
order: 10
---

# API

编译时还需要 Paper API 和 TabooLib 的 `io.izzel.taboolib:common-platform-api:6.5.0-3d05d45`，后者提供入口类继承的 `Plugin`。将 InterData JAR 作为 `compileOnly` 依赖，并在插件描述中声明对 InterData 的依赖。

## Java 示例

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

`InterData.global()` 和 `InterData.server()` 返回相同接口。`peek(key, fallback)` 同步返回，以下方法返回 `CompletableFuture`。

| 方法 | 完成时的结果 |
| --- | --- |
| `get(key)` / `exists(key)` / `ttl(key)` | 值或 null / 是否存在 / 剩余秒数或状态码 |
| `set(key, type, text[, ttl])` / `create(key, type, text[, ttl])` | 新值 / 是否创建 |
| `add(key, amount)` / `sub(key, amount)` | 新数值，增减量传字符串 |
| `append(key, item)` | 完整列表的 JSON 文本 |
| `remove(key)` / `list()` | 是否删除 / 前 100 个有效键 |

非法键名可能同步抛错。用 `done(future, callback)` 在服务器主线程处理结果或异常，直接注册的 Future 回调没有线程保证。
