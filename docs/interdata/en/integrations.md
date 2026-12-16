---
title: Plugin Integrations
id: integrations
order: 9
---

# Plugin Integrations

**InterData** handles persistent variables and one-time claim flags, while **[InterMenu](intermenu/en/intro.md)** typically serves as the player-facing GUI layer alongside the rest of the suite (see [InterMenu Plugin Integrations](intermenu/en/integrations.md) for the full overview).

## Connecting to InterMenu (Menu UI & Persistent State)

*   **Display variables**: Add keys to `public-keys` and read `%interdata_player_...%` directly inside [InterMenu Menu Configuration](intermenu/en/menu-config.md) titles or lore (see [Placeholders](placeholders.md)). Trigger `menu update` or `menu refresh` after modifying values.
*   **Conditions & actions**: Call `idata peek`, `idata get`, `idata add`, and `idata create` directly inside sub-icon `condition` checks and click `actions` (see [Scripting & Advanced Usage](scripting.md)) for point shops, event switches, or claim guards.
*   **JavaScript & global functions**: In [InterMenu `menu-js`](intermenu/en/scripting.md), call `menu.runKether("idata-api player")`, or copy `examples/functions/InterData.yml` into `plugins/InterMenu/functions/` to use `utils.idata()` (see [InterMenu & JavaScript](javascript.md) and [InterMenu Global Functions](intermenu/en/scripting-functions.md)).

## Pairing with OnlineTime (Daily Playtime Claim Guards)

**[OnlineTime](onlinetime/en/intro.md)** tracks daily online seconds (`%onlineTime_SS%`, see [OnlineTime Placeholders](onlinetime/en/placeholders.md)) without storing claim status. When building a playtime reward menu in **InterMenu**, call `idata create player <key> boolean true ttl 1d` (or a date-scoped key) on click to prevent duplicate claims, and drive the claimed/unclaimed icon states from InterData placeholders (see [OnlineTime Plugin Integrations](onlinetime/en/integrations.md)).

## Pairing with BiliOneKeyReward (Awarding Points from Video Claims)

**[BiliOneKeyReward](bilionekeyreward/en/intro.md)** runs Kether in its [Video Rewards](bilionekeyreward/en/rewards.md) `actions`. On a verified claim, call [InterData Kether actions](scripting.md) such as `idata add player points <amount>` to grant points or flags that immediately appear in [InterMenu](intermenu/en/integrations.md) menus (see [BiliOneKeyReward Plugin Integrations](bilionekeyreward/en/integrations.md)).
