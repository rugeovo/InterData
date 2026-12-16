---
title: 权限
id: perms
order: 4
---

# 权限

| 权限节点 | 用途 | 建议授予 |
| --- | --- | --- |
| `interdata.admin` | 使用 `/idata` 和 `/interdata` 的全部操作 | 服主、可信管理员 |

该权限允许修改其他玩家的变量和全服数据。只想让玩家看到积分时，在 `public-keys` 中加入 `player/points`，再使用 `%interdata_player_points|0%`。

> `public-keys` 只限制 PlaceholderAPI 的输出。请单独检查菜单按钮的执行条件和脚本能修改的键。
