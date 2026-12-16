---
title: 安装与快速开始
id: install
order: 1
---

# 安装与快速开始

## 安装插件

1.  准备 Paper 1.21.11 和 Java 21。首次启动时请确保 TabooLib 能获取运行库。
2.  停服，将 `build/libs/InterData-1.0-SNAPSHOT.jar` 放入 `plugins/`。按需安装 PlaceholderAPI 和 InterMenu。
3.  启动后检查控制台的 `InterData enabled` 和后续数据库日志。单服默认使用 `plugins/InterData/data.db`。

## 验证保存结果

用有 `interdata.admin` 权限的账号逐条执行，等上一条返回后再继续。请使用未占用的测试键。

```text
/idata set global demo.levels list<integer> [1,2]
/idata append global demo.levels 3
/idata get global demo.levels
```

最后一条应返回 `[1,2,3]`。正常重启后只执行最后一条，结果应相同。测试结束可用 `/idata remove global demo.levels` 删除测试键。
