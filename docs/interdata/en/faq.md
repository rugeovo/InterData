---
title: FAQ
id: faq
order: 9
---

# FAQ

## Why does an offline name fail?

Names resolve only for players online here. Replace `Steve` with the full UUID and keep `player`.

## Why does adding 0.5 fail?

An existing `integer` must still have an integral result. Check the old value, then set it as `double` with the desired expiration.

## Why do two servers disagree?

Compare `get` on the same key. If results agree, check cache refresh and the Redis channel. Otherwise check the database URL, player UUID and scope. Server data is partitioned by `server-id`.
