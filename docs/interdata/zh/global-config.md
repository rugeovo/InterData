---
title: 全局配置
id: global-config
order: 5
---

# 全局配置

配置文件位于 `plugins/InterData/config.yml`。修改后重启服务器。

## 默认配置

```yaml
server-id: lobby-1
cache-seconds: 15
public-keys:
  - player/points
  - global/event.enabled
  - server/level

storage: sqlite
mysql:
  url: 'jdbc:mysql://127.0.0.1:3306/interdata?connectTimeout=3000&socketTimeout=5000'
  user: interdata
  password: ''

redis:
  enabled: false
  host: 127.0.0.1
  port: 6379
  user: ''
  password: ''
  channel: interdata:main:invalidate
```

## 配置说明

*   **server-id**　每个子服使用独立且固定的标识。与变量名一样，限 1 至 128 个英文字母、数字、下划线、点、冒号或连字符。
*   **cache-seconds**　缓存有效期为 1 至 3600 秒，默认 15 秒。修改它不会改变变量自身的有效期。
*   **public-keys**　逐项填写 `作用域/键名`，例如 `global/event.enabled`。
*   **storage**　选择 `sqlite` 或 `mysql`。使用 MySQL 时先建库，填写以 `jdbc:mysql:` 开头的地址、用户名和密码。插件创建 `interdata_vars` 表。

## 群组服

所有节点连接同一个 MySQL 库。需要尽快清除其他子服的缓存时，开启 `redis.enabled`，填写相同的 Redis 连接和频道。测试服请另用频道。SQLite 模式下必须关闭 Redis。

在 A 服设置 `global` 变量后，用 B 服的 `get` 核对。Redis 只通知缓存失效，变量仍保存在数据库中。
