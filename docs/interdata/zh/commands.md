---
title: 命令
id: commands
order: 3
---

# 命令

InterData 的主命令为 `/idata`，别名为 `/interdata`。以下命令均需 `interdata.admin`。

将 `<范围>` 替换为 `global`、`server` 或 `player <在线玩家名或完整 UUID>`。离线玩家请填写带连字符的完整 UUID。

## 查询变量

| 语法 | 返回结果 |
| --- | --- |
| `/idata get <范围> <键>` | 查询数据库，缺失时显示“不存在” |
| `/idata peek <范围> <键>` | 读取缓存，未命中时本次返回空文本 |
| `/idata exists <范围> <键>` | 是否存在有效值 |
| `/idata ttl <范围> <键>` | 剩余秒数向上取整，永久为 `-1`，缺失或过期为 `-2` |
| `/idata list <范围>` | 按键名排序，最多列出前 100 个有效键 |

## 修改变量

```text
/idata set <范围> <键> <类型> <值> [--ttl 30m]
/idata create <范围> <键> <类型> <值> [--ttl 30m]
/idata add <范围> <键> <数量>
/idata sub <范围> <键> <数量>
/idata append <范围> <键> <元素>
/idata remove <范围> <键>
```

`set` 覆盖旧值，省略有效期会改为永久。`create` 只在键缺失或已过期时写入。`remove` 返回是否删除了有效值。

### 示例

```text
/idata set player Steve points integer 10 --ttl 2h
/idata sub player Steve points 3
/idata set player Steve rewards list<json> []
/idata append player Steve rewards {"id":"vip","count":1}
```

积分变为 `7`，到期时间保持不变。`add` 和 `sub` 允许负余额，缺失时从零计算。`append` 要求列表已存在，返回追加后的完整列表。命令结果最多显示 2048 个字符。
