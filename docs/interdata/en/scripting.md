---
title: Scripting & Advanced Usage
id: scripting
order: 8
---

# Scripting & Advanced Usage

## Kether actions

In a Kether script with these actions available, `player` refers to the current player. Omit the player name.

```text
idata set player levels list<integer> "[1,2]"
idata append player levels 3
idata get player levels
idata create player gift.vip boolean true ttl 1d
idata add player points 5
idata peek player points
```

*   **Arguments** · Use a literal key and an expression for the value. In `set` and `create` use `ttl 1d`. The command line uses `--ttl 1d`.
*   **Reads** · `peek` returns cached data or empty text immediately. Use `get` to wait for a database result.
*   **Other actions** · Use `exists`, `ttl`, `sub` and `remove` as needed. List keys via the command or API.

Each line illustrates an operation. A `false` result from `create` does not skip the next line. Branch on the result before awarding anything. These actions work directly inside [InterMenu scripts](intermenu/en/scripting.md) and [BiliOneKeyReward reward scripts](bilionekeyreward/en/rewards.md); see [Plugin Integrations](integrations.md).
