# Bugs in 26.4

Each one: what happens, how to make it happen, the cause, the fix, and the build it was checked again in.

## 264-01 | fixed, not checked yet | servers
**What:** Java servers and Top servers went through an outside relay (Heroku), not our Wisp region.
**How:** first start, Multiplayer, join any Java address.
**Cause:** the base saves two outside relays on the first start, and every address without a mode uses "Relay".
**Fix:** no relays by default; Java addresses use the Wisp region, `wss://` addresses connect straight.
**Checked again in:** -

## 264-02 | fixed, not checked yet | storage
**What:** a crash report from 26.2 would show up in 26.4, and worlds would be shared.
**Cause:** same storage names as 26.2.
**Fix:** own names for worlds, packs, settings and crash reports.
**Checked again in:** -

## 264-03 | fixed, not checked yet | worlds
**What:** every world has the grey "no picture" icon in the world list (26.2 too).
**Cause:** the browser port had no PNG writer, so taking the picture was switched off. Reading the picture back could also crash the game.
**Fix:** own PNG writer (`eaglercraftonline/Png.java`); one picture for a world that has none, and a failed read costs only the icon.
**Checked again in:** -

## 264-04 | fixed, not checked yet | menu
**What:** "Join LAN World" needs an outside relay.
**Fix:** the button is "Join a Realm" now.
**Checked again in:** -

## 264-05 | fixed, not checked yet | servers
**What:** Top servers never got their status (players, ping).
**Cause:** 26.4 asks servers from a separate list, and ours weren't in it.
**Fix:** they are now.
**Checked again in:** -

## 264-06 | fixed, not checked yet | menu
**What:** Direct Connection showed "No LAN relay configured" and an empty box.
**Fix:** only there when a relay is set.
**Checked again in:** -
