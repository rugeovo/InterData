---
title: InterMenu 与 JavaScript
id: javascript
order: 0
---

# InterMenu 与 JavaScript

在 [InterMenu](intermenu/zh/scripting.md) 的 `menu-js` 中可以直接获取当前玩家的变量对象。

```js
var d = menu.runKether("idata-api player")
d.done(d.add("points", "5"), function(value, error) {
    if (!player.isOnline()) return
    if (error != null) {
        player.sendMessage("Update failed")
        return
    }
    player.sendMessage("Points: " + value)
})
```

`runKether` 这里只取同步返回的对象。调用 `d.add` 后，在 `done` 回调中使用新的积分。请勿在服务器主线程阻塞等待。

## 可选的全局函数

将项目的 `examples/functions/InterData.yml` 放入 `plugins/InterMenu/functions/`（见 [InterMenu 全局函数](intermenu/zh/scripting-functions.md)），加载后可将第一行换成 `var d = utils.idata()`。另外两个范围用 `utils.idata("global")` 和 `utils.idata("server")`。

保存对象列表时传入 `JSON.stringify(records)`，读取成功后用 `JSON.parse(String(value))` 还原。先检查错误和空值。
