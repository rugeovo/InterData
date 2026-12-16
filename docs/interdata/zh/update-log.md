---
title: 更新日志
id: update-log
order: -1
---

# 更新日志

## 1.0-SNAPSHOT

*   可通过命令、Kether 和 Java API 读写玩家、全局及子服变量。
*   支持给变量设置有效期，对数值做原子加减，或向列表追加一项。
*   PlaceholderAPI 只展示公开键。多服可用 Redis 通知其他子服清除旧缓存。

### 升级前

备份 `config.yml` 和当前数据库。保留原有 `server-id`，否则本服会读到另一组子服变量。切换存储方式时需另行迁移数据。
