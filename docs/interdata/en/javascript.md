---
title: InterMenu & JavaScript
id: javascript
order: 0
---

# InterMenu & JavaScript

In [InterMenu](intermenu/en/scripting.md)'s `menu-js`, request the current player's variables directly.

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

Use `runKether` here to obtain the object synchronously. Read the new balance in the `done` callback after `d.add`. Avoid blocking the server thread.

## Optional helper

Install `examples/functions/InterData.yml` in `plugins/InterMenu/functions/` (see [InterMenu Global Functions](intermenu/en/scripting-functions.md)). Once loaded, replace the first line with `var d = utils.idata()`. Use `utils.idata("global")` or `utils.idata("server")` for other scopes.

Pass `JSON.stringify(records)` when saving an object list. Check for errors and null values before decoding the result with `JSON.parse(String(value))`.
