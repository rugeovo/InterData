---
title: Placeholders
id: placeholders
order: 7
---

# Placeholders

Install PlaceholderAPI and use these variables in a compatible scoreboard or [InterMenu](intermenu/en/menu-config.md) (see [Plugin Integrations](integrations.md)).

```text
%interdata_player_points|0%
%interdata_global_event.enabled|false%
%interdata_server_level|0%
```

The scope follows the first underscore and the key follows the second. Text after the vertical bar is the fallback, which defaults to an empty string.

## Why does the first request show zero?

1.  Check for `player/points` in `public-keys`. Unlisted keys always return the fallback.
2.  A cache miss returns the fallback immediately and starts a background read. Refresh to see the loaded value.
3.  Check `/idata get player Steve points` and have Steve run `/papi parse me %interdata_player_points|missing%`. This distinguishes a real `0` from a fallback.
