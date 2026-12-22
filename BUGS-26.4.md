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
