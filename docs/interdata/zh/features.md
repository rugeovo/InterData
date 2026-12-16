---
title: 功能特性
id: features
order: 2
---

# 功能特性

## 变量保存在哪里？

| 作用域 | 归属 | 命令示例 |
| --- | --- | --- |
| `player` | 玩家 UUID，改名后 UUID 不变即可沿用 | `/idata get player Steve points` |
| `global` | 使用同一数据库的所有子服 | `/idata get global event.enabled` |
| `server` | 当前配置的 `server-id` | `/idata get server level` |

不同作用域可以使用相同的键名。两个子服各用自己的 SQLite 文件时，`global` 也只在各自的文件中生效。

## 只允许领取一次

```text
/idata create player Steve gift.vip boolean true --ttl 1d
```

首次创建返回 `true`，有效期内再次创建返回 `false`。`1d` 从创建时起算 24 小时，跨过零点仍有效。

> **提示**　只在创建成功时发奖。创建记录和外部发奖分两步执行，发奖失败时需核对记录后补发。
