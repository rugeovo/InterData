---
title: 占位符
id: placeholders
order: 7
---

# 占位符

安装 PlaceholderAPI 后，在支持它的计分板或 [InterMenu 菜单](intermenu/zh/menu-config.md)中填写以下变量（菜单联动说明见[插件联动](integrations.md)）。

```text
%interdata_player_points|0%
%interdata_global_event.enabled|false%
%interdata_server_level|0%
```

第一个下划线后是作用域，第二个下划线后是键名。竖线后填写回退文本，省略时返回空文本。

## 为什么刚打开时显示 0？

1.  检查 `public-keys` 是否包含 `player/points`。未公开的键始终返回回退文本。
2.  缓存未命中时，本次立即回退并在后台加载。下一次刷新才能看到加载结果。
3.  用 `/idata get player Steve points` 确认真值，再让 Steve 执行 `/papi parse me %interdata_player_points|missing%`。这样就能区分真实的 `0` 和回退文本。
