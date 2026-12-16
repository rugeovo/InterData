---
title: Installation & Quick Start
id: install
order: 1
---

# Installation & Quick Start

## Installation

1.  Prepare Paper 1.21.11 and Java 21. TabooLib needs access to its runtime libraries on first start.
2.  Stop the server and copy `build/libs/InterData-1.0-SNAPSHOT.jar` to `plugins/`. Install PlaceholderAPI and InterMenu if needed.
3.  Start the server. Look for `InterData enabled` and check for subsequent database errors. The default database is `plugins/InterData/data.db`.

## Verify persistence

Use an account with `interdata.admin` and an unused test key. Wait for each result before continuing.

```text
/idata set global demo.levels list<integer> [1,2]
/idata append global demo.levels 3
/idata get global demo.levels
```

Expect `[1,2,3]`. Restart normally and run only the last command. The result should be unchanged. Clean up with `/idata remove global demo.levels`.
