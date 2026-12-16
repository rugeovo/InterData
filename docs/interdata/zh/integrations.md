---
title: 插件联动
id: integrations
order: 9
---

# 插件联动

**InterData** 负责持久化变量与防重标记，通常由 **[InterMenu](intermenu/zh/intro.md)** 承担界面呈现与交互入口，并可与其他配套插件组合使用（总览见 [InterMenu 生态整合与插件联动](intermenu/zh/integrations.md)）。

## 接入 InterMenu（菜单界面与状态持久化）

*   **展示变量**：把需要公开的键加入 `public-keys` 后，在 [InterMenu 菜单配置](intermenu/zh/menu-config.md) 的图标标题或 Lore 中直接填写 `%interdata_player_...%`（见[占位符](placeholders.md)），变量变更后通过 `menu update` 或 `menu refresh` 同步画面。
*   **条件与动作**：在子图标 `condition` 与点击 `actions` 中直接使用 `idata peek`、`idata get`、`idata add`、`idata create` 等 [Kether 动作](scripting.md)，即可实现积分扣费、活动开关或限量领取。
*   **JS 与全局函数**：在 [InterMenu `menu-js`](intermenu/zh/scripting.md) 中调用 `menu.runKether("idata-api player")`，或将 `examples/functions/InterData.yml` 放入 `plugins/InterMenu/functions/` 后使用 `utils.idata()`（详见[InterMenu 与 JavaScript](javascript.md) 与 [InterMenu 全局函数](intermenu/zh/scripting-functions.md)）。

## 配合 OnlineTime（每日在线时长奖励防重）

**[OnlineTime](onlinetime/zh/intro.md)** 只统计玩家当日在线秒数（`%onlineTime_SS%`，见 [OnlineTime 占位符](onlinetime/zh/placeholders.md)），不记录奖励是否已领取。通过 **InterMenu** 搭建每日在线领奖菜单时，可在点击动作中调用 `idata create player <键名> boolean true ttl 1d`（或按日期命名键）作为防重标记，并用 InterData 占位符切换「可领取 / 已领取」图标（参见 [OnlineTime 插件联动](onlinetime/zh/integrations.md)）。

## 配合 BiliOneKeyReward（视频奖励发放积分）

**[BiliOneKeyReward](bilionekeyreward/zh/intro.md)** 的[视频奖励](bilionekeyreward/zh/rewards.md) `actions` 使用 Kether 执行。核验通过后可直接调用 `idata add player points <数值>` 等 [Kether 动作](scripting.md)发放积分或记录状态，并在 [InterMenu](intermenu/zh/integrations.md) 菜单中统一展示与消费（参见 [BiliOneKeyReward 插件联动](bilionekeyreward/zh/integrations.md)）。
