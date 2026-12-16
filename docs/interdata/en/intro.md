---
title: Introduction
id: intro
order: 0
---

# Introduction

![InterData Poster](../poster.png)

**InterData** stores variables for your Minecraft server. Track each player's points, share an event switch across a network or store a separate level for each server.

## A first example

```text
/idata add player Steve points 5
/idata get player Steve points
```

If Steve is online and has no `points` yet, the first command adds 5 to zero. The second reads `5`. Run the first command again to reach `10`.

## Choosing an interface

*   **Administration** · Inspect or change values using [commands](commands.md).
*   **Scoreboards** · Display cached values with [placeholders](placeholders.md).
*   **Quests and rewards** · Wait for the write result in [Kether](scripting.md) or the [API](api.md) before continuing.
*   **Menus & integrations** · Display and update variables inside [InterMenu](intermenu/en/intro.md) and combine with companion plugins; see [Plugin Integrations](integrations.md).
