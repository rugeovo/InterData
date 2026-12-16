# InterData

为 Paper 1.21.11 和 TabooLib 6.5 共享核提供动态变量。参见[设计文档](docs/设计文档.md)。

## 安装与验证

将 `build/libs/InterData-1.0-SNAPSHOT.jar` 放进服务器 plugins 目录，使用 Java 21 启动。首次加载时 TabooLib 需要能取得运行库。默认使用 `plugins/InterData/data.db`。InterMenu 和 PlaceholderAPI 均为可选插件。

由 OP 或持有 `interdata.admin` 的管理员执行。以下使用同一全局键，重启后最后一条仍应返回 [1,2,3]。

```text
/idata set global demo.levels list<integer> [1,2]
/idata append global demo.levels 3
/idata get global demo.levels
```

### 在已有的 InterMenu 菜单中使用 JS

1. 可选地复制 [InterData.yml](examples/functions/InterData.yml) 到 `plugins/InterMenu/functions/`。项目不会在服主不知情时改写其他插件的文件。
2. 将[计数器示例](examples/menus/InterDataDemo.yml)放进 `plugins/InterMenu/menus/`，或只取需要的片段。左键调用 JS，右键直接执行 Kether。
3. 未安装函数文件时，用 `menu.runKether("idata-api player")` 替代 `utils.idata()`。不要通过 runKether 发异步写入。

```js
var d = utils.idata()
var current = d.peek("points", 0) // 本地快照
var records = [{id:"vip", count:2}, {id:"gift", count:1}]
d.done(d.set("rewards", "list<json>", JSON.stringify(records)), function(value, error) {
    if (error != null) return
    var saved = JSON.parse(String(value))
    if (player.isOnline()) player.sendMessage("已保存 " + saved.length + " 条奖励")
})
```

```js
var d = utils.idata()
d.done(d.get("rewards"), function(value, error) {
    if (error != null || value == null) return
    var rewards = JSON.parse(String(value))
    if (player.isOnline() && rewards.length) player.sendMessage(String(rewards[0].id))
})
```

`utils.idata("global")` 与 `utils.idata("server")` 方法相同。JS 写入的第三个参数传文本，布尔值传 "true" 或 "false"，复合值用 JSON.stringify。peek 的默认值只在缓存缺失或过期时使用，不覆盖 false 和 0。冷读会发起后台加载，本次仍返回默认值。需要首次展示准确时，在 events.open 中用 Kether get 预读。标题早于 open 构建。

### 操作速查

| JS / Java 方法 | 行为 |
| --- | --- |
| peek(key, fallback) | 唯一同步读取，缓存未命中立即回退 |
| get(key) / exists(key) / ttl(key) | 查询数据库，ttl 返回秒数，-1 永久，-2 不存在 |
| set(key, type, text[, ttl]) | 替换并返回新值，省略 TTL 即永久 |
| create(key, type, text[, ttl]) | 只有不存在或已过期才能创建，返回是否成功 |
| add(key, amount) / sub(key, amount) | 数值原子加减，amount 传文本，允许负余额 |
| append(key, item) | 原子追加一项，返回整个列表的 JSON 文本 |
| remove(key) / list() | 删除并返回是否存在，或列出前 100 个有效键 |
| done(future, callback) | 在服务器线程回调 (value, error)，不可阻塞等待 |

Java 插件声明对 InterData 的依赖并以 compileOnly 方式引用 JAR。入口为 `github.rugeovo.interdata.InterData.player(uuid)`、`InterData.global()`、`InterData.server()`。直接操作 Future 时不能假定回调线程。无效键名可同步抛错，异步失败通过 Future 返回。命令输出最多 2048 字符。

### Kether 与命令

Kether 动作直接写进现有动作链。peek 和 idata-api 同步返回，其余动作等待异步结果。值可替换为表达式，例如 `menu-get amount`。键名是固定 token，动态键建议用 JS 方法传参。

```text
idata set player levels list<integer> "[1,2]"
idata append player levels 3
idata get player levels
idata create player gift.vip boolean true ttl 1d
idata add player points 5
idata peek player points
idata set server level integer 7
idata set global event.enabled boolean true
```

```text
/idata set player Steve rewards list<json> [{"id":"vip","count":2}]
/idata append player Steve rewards {"id":"new","count":1}
/idata create player Steve gift.daily boolean true --ttl 1d
/idata ttl player Steve gift.daily
/idata list player Steve
/idata remove player Steve gift.daily
```

玩家离线时用完整 UUID 替代 Steve。TTL 单位 s、m、h、d 按连续时长计算。create 可用于抢占资格，外部发奖失败需要业务自行补偿。单值上限 64 KiB。命令中的 JSON 应使用紧凑格式，包含敏感信息或特殊空白的值建议走 API。

### PAPI 与多服

`%interdata_player_points|0%`、`%interdata_global_event.enabled|false%`、`%interdata_server_level|0%` 只读取配置 public-keys 允许的缓存值。分隔符 | 后是默认值。

多服先创建一个专用 MySQL 库，所有节点在 [config.yml](src/main/resources/config.yml) 中选择 mysql，填同一数据库、各自不同的 server-id，并按需开启同一 Redis 频道。配置改动后重启。切换存储不会迁移旧数据。请限制数据库用户权限，Redis 使用可信内网，本版本使用普通 TCP。Pub/Sub 只通知缓存失效，默认最长缓存时间 15 秒。SQL 写入走单实例串行队列，适合小型变量，未做大规模负载测试。

## 构建与测试

`./gradlew.bat build`。本机可用 `./gradlew.bat --offline build`，缺失的离线 Maven 构件可复用同级测试服的标准依赖。默认单测使用临时 SQLite 和 Nashorn。额外设置 INTERDATA_TEST_MYSQL（独立测试库的 JDBC URL）、INTERDATA_TEST_USER、INTERDATA_TEST_PASS、INTERDATA_TEST_REDIS_PORT（本机临时 Redis 端口），用 `--rerun-tasks` 执行集成测试。仅使用隔离库，测试会建表和清理过期记录。

2026-12-12 验证了 6 项自动化测试，含 MySQL 8.0.45、Redis 8.4.1 双实例测试。隔离 Paper 1.21.11 上验证了 SQLite 重启、无可选插件启动、PAPI 2.12.3 公开键和回退值。使用真实 InterMenu 和模拟 Player、Chest 执行 Kether 与 menu-js，确认列表读写和服务器线程回调。未使用真人客户端点击示例菜单。
