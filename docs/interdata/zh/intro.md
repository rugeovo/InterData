---
title: 简介
id: intro
order: 0
---

# 简介

![InterData 海报](../poster.png)

**InterData** 用来保存服务器上的变量。例如，您可以记录每位玩家的积分、设置全服活动开关，或为每个子服单独保存等级。

## 第一个例子

```text
/idata add player Steve points 5
/idata get player Steve points
```

如果在线玩家 Steve 之前没有 `points`，第一条命令会从 0 开始加 5，第二条会读到 `5`。再执行一次加分，结果就是 `10`。

## 选择使用方式

*   **服主调试**　用[命令](commands.md)直接检查或修改变量。
*   **计分板展示**　用[占位符](placeholders.md)读取本服缓存。
*   **任务与奖励**　用 [Kether](scripting.md) 或 [API](api.md) 等待写入结果，再决定下一步。
*   **菜单与生态联动**　通过 [InterMenu](intermenu/zh/intro.md) 展示和读写变量，并配合其他配套插件使用，详见[插件联动](integrations.md)。
