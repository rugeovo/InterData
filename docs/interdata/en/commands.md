---
title: Commands
id: commands
order: 3
---

# Commands

Use `/idata` or its alias `/interdata`. All commands require `interdata.admin`.

Replace `<scope>` with `global`, `server` or `player <online name or full UUID>`. Use a full hyphenated UUID for offline players.

## Reading variables

| Syntax | Result |
| --- | --- |
| `/idata get <scope> <key>` | Database value or `不存在` if absent |
| `/idata peek <scope> <key>` | Cached value or empty text on a miss |
| `/idata exists <scope> <key>` | Whether a live value exists |
| `/idata ttl <scope> <key>` | Seconds left rounded up, `-1` for permanent, `-2` for missing or expired |
| `/idata list <scope>` | First 100 live keys ordered by name |

## Writing variables

```text
/idata set <scope> <key> <type> <value> [--ttl 30m]
/idata create <scope> <key> <type> <value> [--ttl 30m]
/idata add <scope> <key> <amount>
/idata sub <scope> <key> <amount>
/idata append <scope> <key> <item>
/idata remove <scope> <key>
```

`set` replaces the value and makes it permanent if you omit the duration. `create` writes only if absent or expired. `remove` reports whether a live value was removed.

### Examples

```text
/idata set player Steve points integer 10 --ttl 2h
/idata sub player Steve points 3
/idata set player Steve rewards list<json> []
/idata append player Steve rewards {"id":"vip","count":1}
```

Points drop to `7` with the original expiry. `add` and `sub` start at zero for missing keys and allow negative balances. `append` requires an existing list and returns the updated list. Command output is limited to 2,048 characters.
