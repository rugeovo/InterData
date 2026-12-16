---
title: 脚本与高级用法
id: scripting
order: 8
---

# 脚本与高级用法

## Kether 动作

在支持这些动作的 Kether 脚本中，`player` 指当前执行玩家，无需再写玩家名。

```text
idata set player levels list<integer> "[1,2]"
idata append player levels 3
idata get player levels
idata create player gift.vip boolean true ttl 1d
idata add player points 5
idata peek player points
```

*   **参数**　键名写固定值，输入值可以是表达式。`set` 和 `create` 使用 `ttl 1d`，命令行才用 `--ttl 1d`。
*   **读取**　`peek` 同步读取，缺失时返回空文本。需要准确结果时使用 `get`，动作链会等待异步结果。
*   **其他操作**　还支持 `exists`、`ttl`、`sub`、`remove`。列出键请使用命令或 API 的 `list`。

上面每行展示一种用法。`create` 返回 `false` 时不会自动跳过下一行，发奖前要判断返回值。这些动作可直接用于 [InterMenu 脚本](intermenu/zh/scripting.md)和 [BiliOneKeyReward 奖励脚本](bilionekeyreward/zh/rewards.md)，更多组合见[插件联动](integrations.md)。
