# Bugs in 26.4

Each one: what happens, how to make it happen, the cause, the fix, and the build it was checked again in.

## 264-01 | fixed | servers
**What:** Java servers and Top servers went through an outside relay (Heroku), not our Wisp region.
**How:** first start, Multiplayer, join any Java address.
**Cause:** the base saves two outside relays on the first start, and every address without a mode uses "Relay".
**Fix:** no relays by default; Java addresses use the Wisp region, `wss://` addresses connect straight.
**Checked again in:** U5, build 3234c6b6

## 264-02 | fixed | storage
**What:** a crash report from 26.2 would show up in 26.4, and worlds would be shared.
**Cause:** same storage names as 26.2.
**Fix:** own names for worlds, packs, settings and crash reports.
**Checked again in:** U5, build 3234c6b6

## 264-03 | fixed | worlds
**What:** every world has the grey "no picture" icon in the world list (26.2 too).
**Cause:** the browser port had no PNG writer, so taking the picture was switched off. Reading the picture back could also crash the game.
**Fix:** own PNG writer (`eaglercraftonline/Png.java`); one picture for a world that has none, and a failed read costs only the icon.
**Checked again in:** U5, build 3234c6b6

## 264-04 | fixed | menu
**What:** "Join LAN World" needs an outside relay.
**Fix:** the button is "Join a Realm" now.
**Checked again in:** U5, build 3234c6b6

## 264-05 | fixed | servers
**What:** Top servers never got their status (players, ping).
**Cause:** 26.4 asks servers from a separate list, and ours weren't in it.
**Fix:** they are now.
**Checked again in:** U5, build 3234c6b6

## 264-06 | fixed | menu
**What:** Direct Connection showed "No LAN relay configured" and an empty box.
**Fix:** only there when a relay is set.
**Checked again in:** U5, build 3234c6b6

## 264-07 | fixed | servers
**What:** servers with online mode (Microsoft login) can't be joined: "Failed to log in: Invalid Minecraft session join request."
**How:** sign in with Microsoft, join any 26.4 server in online mode.
**Cause:** the page only let the old login code through (hexadecimal). With 26.4's new encryption (X25519) it is 40 characters from 0-9 and A-V.
**Fix:** both kinds are allowed.
**Checked again in:** U5, build 52de4604: Mojang's 26.4 server gets the right code (server test)

## 264-08 | fixed, not checked yet | servers
**What:** after 264-07 was fixed, joining an online-mode server still failed: "DecoderException: IndexOutOfBoundsException", right after the login.
**Cause:** 26.4 makes the start value of the encryption with `java.util.Random.nextBytes`. The browser's library has a different `nextBytes` (also after B-058), so the first 16 bytes came out wrong.
**Fix:** the exact Java steps in `StreamCryptoUtils`. The 1.20 chat's TRandom has the same gap.
**Checked again in:** -

## 264-09 | fixed, not checked yet | worlds
**What:** closing the tab without "Save and Quit" lost up to 5 minutes: blocks were kept, but the inventory and where you stood weren't.
**Cause:** players are only written in the full save, every 5 minutes.
**Fix:** in the browser the full save runs every 30 seconds.
**Checked again in:** -

## 264-10 | fixed, not checked yet | worlds
**What:** closing the tab or reloading in your own world didn't ask anything.
**Fix:** the browser asks "Leave site?" while you are in your own world. Not on servers, not in the menus.
**Checked again in:** -

## 264-11 | fixed, not checked yet | crash
**What:** the game crashes ("dereferencing a null pointer") while you type a command. The unchanged base does it too.
**How:** in a world, type `/execute if items entity @s container.* diamond`. It stops at "cont".
**Cause:** the commands screen keeps names in a Guava map with weak values. When the browser has cleaned up one of them, Guava calls a method that isn't in the build. The kit already works around this in `ResourceKey`, but not in `PlaceholderRegistries` and `EncoderCache` (item data).
**Fix:** normal maps in `PlaceholderRegistries`, no `softValues()` in `EncoderCache` (it is limited to 512 entries anyway). 26.2 doesn't have `PlaceholderRegistries`.
**Checked again in:** -
