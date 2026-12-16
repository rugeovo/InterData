---
title: Variable Types & Expiration
id: types
order: 6
---

# Variable Types & Expiration

## Value syntax

| Type | Input | Meaning |
| --- | --- | --- |
| `string` | `VIP` | Plain text |
| `integer` | `42` | Signed 64-bit integer |
| `double` | `1.5` | Finite number |
| `boolean` | `true` | Lowercase `true` or `false` |
| `json` | `{"id":"vip"}` | Top-level object |
| `list<string>` | `["vip","gift"]` | Every element must be a string |

Use any of the five base types for T in `list<T>`. A `list<integer>` accepts `[1,2]` and rejects `["1","2"]`. The encoded size limit is 64 KiB per value, including the entire list after an append.

## Expiration

Use a positive integer and one lowercase unit, such as `30s`, `5m`, `2h` or `1d`. Both `0s` and `1h30m` are invalid. Expired keys read as absent even before database cleanup.
