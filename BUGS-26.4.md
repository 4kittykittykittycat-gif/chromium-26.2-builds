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

## 264-08 | fixed | servers
**What:** after 264-07 was fixed, joining an online-mode server still failed: "DecoderException: IndexOutOfBoundsException", right after the login.
**Cause:** 26.4 makes the start value of the encryption with `java.util.Random.nextBytes`. The browser's library has a different `nextBytes` (also after B-058), so the first 16 bytes came out wrong.
**Fix:** the exact Java steps in `StreamCryptoUtils`. The 1.20 chat's TRandom has the same gap.
**Checked again in:** U5, build 51228139045: joined Mojang's 26.4 server in online mode, chatted, left (server test)

## 264-09 | fixed | worlds
**What:** closing the tab without "Save and Quit" lost up to 5 minutes: blocks were kept, but the inventory and where you stood weren't.
**Cause:** players are only written in the full save, every 5 minutes.
**Fix:** in the browser the full save runs every 30 seconds.
**Checked again in:** U5, build 795837d7

## 264-10 | fixed | worlds
**What:** closing the tab or reloading in your own world didn't ask anything.
**Fix:** the browser asks "Leave site?" while you are in your own world. Not on servers, not in the menus.
**Checked again in:** U5, build 795837d7

## 264-11 | fixed | crash
**What:** the game crashes ("dereferencing a null pointer") while you type a command. The unchanged base does it too.
**How:** in a world, type `/execute if items entity @s container.* diamond`. It stops at "cont".
**Cause:** the commands screen keeps names in a Guava map with weak values. When the browser has cleaned up one of them, Guava calls a method that isn't in the build. The kit already works around this in `ResourceKey`, but not in `PlaceholderRegistries` and `EncoderCache` (item data).
**Fix:** normal maps in `PlaceholderRegistries`, no `softValues()` in `EncoderCache` (it is limited to 512 entries anyway). 26.2 doesn't have `PlaceholderRegistries`.
**Checked again in:** U5, build 795837d7

## 264-12 | fixed | worlds
**What:** your own worlds stay at 2 chunks of view and simulation distance, whatever Video Settings says. The unchanged base has it too.
**Cause:** the game starts a world with 2 chunks so you get in fast, and `terrainReady()` lifts that limit. In 26.4 nothing called it any more.
**Fix:** `LevelLoadingScreen` calls it when the terrain is ready, like 26.2.
**Checked again in:** U5, build 795837d7: markers at 24, 40 and 56 blocks all visible at 4 chunks

## 264-13 | fixed | worlds
**What:** the same world can be opened in two tabs. Both save, and that can ruin it.
**How:** open a world, open the game in a second tab, open the same world.
**Cause:** the world's lock file doesn't exist in a browser; the check only knew its own tab.
**Fix:** a browser lock (Web Locks) per world. The other tab shows Java's "Locked by another running instance of Minecraft" and can't play, edit or delete it. The lock is gone when the tab closes or crashes.
**Checked again in:** U5, build 795837d7

## 264-14 | fixed | settings
**What:** Options > Resource Packs does nothing.
**Cause:** the screen watches the pack folder for changes, which browsers can't do ("newWatchService is a link-only stub"). 26.2's browser version of this screen never made it into the 26.4 kit.
**Fix:** 26.2's importer, with these changes: the button is "Open Pack Folder" and opens the computer's file window, zips can be dragged in, plain reasons when a file is refused, no number behind the name, and packs are stored in `v264_resourcePacks` instead of with the worlds.
**Checked again in:** U5, build 4b738844: small, 50 MB, broken, no pack, no zip, cancel, drag in, delete, order, after a restart, inside a world

## 264-15 | fixed | worlds
**What:** no warning when the browser blocks storage (worlds are gone when the tab closes) or when storage is almost full.
**Fix:** a message before you pick a world when storage is blocked, and one in chat when less than 50 MB is left.
**Checked again in:** U5, build 795837d7

## 264-16 | fixed | menu
**What:** the time in the world list, chat reports and screenshot names is UTC, not your own time.
**Fix:** the browser's time zone.
**Checked again in:** U5, build 795837d7

## 264-17 | fixed | menu
**What:** Edit World > "Open World Folder" does nothing.
**Fix:** greyed out, like "Open Backups Folder". "Make Backup" downloads the world.
**Checked again in:** U9: greyed out, seen

## 264-18 | open, speed only | graphics
**What:** terrain is built on the main thread. 26.2 has extra workers for it.
**Cause:** the 26.4 kit's renderer isn't connected to the workers; most of their code isn't in the kit.
**Checked again in:** open: only speed, right after a world has loaded

## 264-19 | fixed | worlds
**What:** Create New World > More > Experiments and Data Packs throw you back to the title: "Failed to copy packs". And data packs were stored with the world but never loaded. 26.2 has the same code.
**Cause:** the screens want a temp folder, and there was no `/tmp` in the browser. The world server only knew the built-in packs.
**Fix:** a temp folder, emptied at every start. The world server loads the packs from `worlds/<name>/datapacks`. Re-Create World keeps them.
**Checked again in:** U5, build e2806c72: a data pack with a function that runs on load, and an experiment

## 264-20 | fixed | realms
**What:** opening a realm always waits 5 seconds and then uses the slower backup connection.
**Cause:** the login library replaces the browser's `WebSocket` with its own, and the direct connection to the Realms hub went through that one. It never connects.
**Fix:** the page keeps the browser's own `WebSocket` before the library loads, and uses it for the hub.
**Checked again in:** U5, build e2806c72: the code shows after 1.2 s

## 264-21 | fixed | realms, servers
**What:** unclear messages. A guest was cut off without a reason when the host closed the realm. Failed connections said things like "Relay WebSocket disconnected: closed normally without a server reason (code 1000)".
**Fix:** guests see "The host closed the realm." The other messages are in plain words, the technical text is in the log.
**Checked again in:** U5, build e2806c72

## 264-22 | fixed | mouse
**What:** after a server's resource pack has loaded, the camera doesn't move and nothing says why.
**Cause:** browsers only capture the mouse shortly after a click.
**Fix:** "Click to keep playing" shows whenever the game wants the mouse and doesn't have it, like in 26.2.
**Checked again in:** U5, build e2806c72

## 264-23 | fixed | worlds
**What:** a world with a data pack that has functions crashes while loading: "CompletableFuture observed before completion".
**Cause:** the browser's CompletableFuture runs callbacks from a queue. `join()` inside a callback gave up although the step it waited for was next in that queue. 26.2 has the same class.
**Fix:** `join()` and `get()` run the queue first.
**Checked again in:** U5, build e2806c72

## 264-24 | fixed | settings
**What:** "Default" is red in Resource Packs and Data Packs, as if it were for another version.
**Cause:** the page's `pack.mcmeta` still has 26.2's number (88 instead of 104).
**Fix:** the game's own data comes first, like the text "The default look and feel of Minecraft".
**Checked again in:** U5, build e2806c72

## 264-25 | fixed | worlds
**What:** the Experiments screen is empty. Java 26.4 has three: villager trades, minecarts, redstone.
**Cause:** the browser build couldn't look for packs inside the game's own files.
**Fix:** it can now.
**Checked again in:** U5, build e2806c72: all three listed, redstone turned on

## 264-26 | fixed | worlds, freeze
**What:** after a world has crashed, Singleplayer hangs on "Starting Integrated Server" until the page is reloaded. Cancel is grey.
**How:** let a world crash (for example with the data pack from 264-23), press Continue, open Singleplayer.
**Cause:** the crashed world server was kept and never answers.
**Fix:** it is thrown away once you're back in the menu, and the next world gets a new one. Cancel works after 6 seconds.
**Checked again in:** U5, build e2806c72

## 264-27 | fixed | worlds
**What:** Safe Mode for a world with a broken data pack crashes the world: only the page knew about it, not the world server. The report window also covered the text and half the button, and the reason was hidden by "Unknown format conversion: n".
**Fix:** the world server falls back to Safe Mode too. The window sits between the text and the button. The reason shows.
**Checked again in:** U9: the question comes, Safe Mode opens the world

## 264-28 | fixed | account
**What:** after signing in with Microsoft, Edit Profile says "Uses your account's skin" but shows and wears a default skin until the page is reloaded.
**Cause:** the screen kept the skin that was chosen when it was opened, and Done wrote that one back over the account's skin.
**Fix:** the screen follows the account's skin. "Add Skin" and "Clear List" are hidden while an account's skin is worn. After a failed sign-in there is "Try again".
**Checked again in:** build 8982749b (pretend Microsoft account): skin right after signing in and after a restart, Try again works

## 264-29 | fixed | menu
**What:** the player in Edit Profile looked away from the mouse: mouse on the right, face to the left. All 26.2 versions had it too.
**Cause:** the turning direction had the wrong sign.
**Fix:** turned around.
**Checked again in:** 26.2 U6 builds (all four look at the mouse)

## 264-30 | fixed | worlds
**What:** blocks can stay invisible: half of a freshly placed platform wasn't there and the player fell through it, until he went away and came back. All 26.2 versions had it too (found on Lunar).
**How:** teleport somewhere new and change blocks there (command, explosion, falling sand, another player) while the area is still loading. Also beyond the simulation distance.
**Cause:** the browser version sends a chunk as soon as it is complete, but block and light changes were only passed on once the chunk "ticks". Everything in between was lost.
**Fix:** changes are passed on for every chunk that is complete (`ChunkHolder.getChunkToBroadcast`, `ServerChunkCache`).
**Checked again in:** Lunar U7 (platform complete, player stays on it)

## 264-31 | fixed | crash
**What:** the game stands still and then crashes with "Out of memory", though there is plenty. Seen after a few minutes of typing commands with the chat open.
**How:** Tab completion, then keep typing commands; more text on the screen makes it faster. The timing depends on when Chrome cleans up. All 26.2 versions have the same code.
**Cause:** the build allows 32 MB of direct memory. Every frame took new buffers for the graphics card, and they only came back when Chrome cleaned up.
**Fix:** the buffers are used again right away (`ShadowPool`), and up to 128 MB are allowed.
**Checked again in:** U8 to U14: the steps that stopped it 4 of 4 times run on

## 264-32 | fixed | crash
**What:** after a crash the page stands still for 30 seconds before the crash screen shows. All 26.2 versions too.
**Cause:** the emergency save waits for the world in a loop that never gave the browser a turn once drawing had stopped, so the world's "saved" never arrived.
**Fix:** the loop pauses for a moment each round.
**Checked again in:** U8

## 264-33 | fixed | small
**What:** two errors in the browser console when switching fullscreen on and off ("superseded by a subsequent lock()", "Permissions check failed").
**Fix:** a refused keyboard lock is ignored, as it only means that Escape works the browser's way.
**Checked again in:** U8 to U14: no page errors

## 264-34 | fixed | crash
**What:** opening Advancements crashes the game ("/ by zero") as soon as you have one advancement with a tab. In a fresh world it opens fine, that's why it wasn't seen before.
**How:** `/advancement grant @s everything` or just play a bit, then press L.
**Cause:** TeaVM's library: `get` on an empty `Map.copyOf(...)` calculates `% 0` (`containsKey` has the check, `get` doesn't). 26.2 has the same library, but asks it in another way there.
**Fix:** corrected `TTemplateCollections` in `runtime-fixes.jar`, source in `wasm-toolchain/chromium-compiler/fixes`. It also fixes keys with the smallest possible hash code (wrong place in the table, crash). **For the other versions built with TeaVM 0.13.1 too.**
**Checked again in:** U9 to U14: opens, scrolls, all tabs

## 264-35 | fixed | graphics
**What:** a freshly placed floor is pitch black in daylight in one chunk, and stays so. All 26.2 versions share the code (seen on OneClient U9).
**How:** change many blocks in an area that has only just loaded (command, explosion, another player). More likely on slow computers.
**Cause:** two things. (1) The game takes only about 10 light packets per frame; a block that changed while its chunk still waited for its light started that section at zero light. (2) The browser version sends a chunk as soon as it is complete, even if the light of blocks that have just changed isn't worked out yet, and light changes only go to players at the edge of their view. Seen: the same ground is bright once it is sent again.
**Fix:** (1) the waiting light of a chunk and its neighbors is applied before a block changes (`ClientLevel.applyQueuedLight`, U10). (2) For 30 seconds after such a chunk was sent, its light and that of its neighbors goes to everyone (`ChunkMap.lightFollowsChunk`, U12).
**Checked again in:** U12: 12 of 12 floors bright on a slowed down computer (U9 and U11: 1 in 2 had black parts)

## 264-36 | fixed | crash
**What:** U10 throws you out of the world ("Internal Exception: NullPointerException") as soon as a block changes in an area that is still loading.
**Cause:** the light fix (264-35) removes entries while going through an `ArrayDeque`. TeaVM's version of that moves the wrong way afterwards and reads empty places (B-015 of chromium-1.20). The game itself uses such lists in many places too.
**Fix:** all the corrected collections and buffers of chromium-1.20 are in `runtime-fixes.jar` now (B-014, B-015, B-017, B-029): `ArrayDeque`, `BitSet` (lost bits when written out, light and saves use it), `PriorityQueue`, `TreeMap`, `LinkedList`, `AbstractList`, `Deflater`, `InflaterInputStream.skip`, and direct memory starts at zero. **For the other versions built with TeaVM 0.13.1 too.** U10 was never given to anyone.
**Checked again in:** U11, U12: worlds, inventories and commands work, nobody is thrown out

## 264-37 | fixed | tag
**What:** the logo is missing in chat as soon as a server formats lines (ranks, colors, arrows), in singleplayer, and without the launcher or an account. My own name never shows over my head in F5.
**Fix:** the sender comes from the game if it knows it, else from the line's click, hover or insertion, else from the first word that is a player in the tab list, without color codes. Only the sender counts; lines the game makes itself have no sender. My own name always has the logo, in the color the account server gave last (kept on the device, gray before that). Typed logo characters are taken out. In Premade, Chromium Social's own tab and head logos are off, ours does all three places.
**Checked again in:** U13, U14: all lines, tab list and heads, in singleplayer, in a realm, without an account

## 264-38 | fixed | worlds, freeze
**What:** the world stops for ever: commands don't answer, blocks don't break, you fall through the ground. No message. In all five versions, also in U9 and before.
**How:** teleport (`/tp`) to a place that isn't loaded yet, best soon after joining. Happens about once in 5 to 10 tries.
**Cause:** the teleport waits for its destination and then moved the player inside the "done" signal of that chunk. All "done" signals stood in one line for the whole world. If the move needed one more chunk, it waited for a signal that stood behind it.
**Fix:** the move is a task of its own (`TeleportCommand`), and every thread has its own line of signals (`TCompletableFuture`).
**Checked again in:** U14: 24 and 21 new worlds in a row, none stopped (before: 1 in 5 to 10)

## 264-39 | fixed in the code, not in U14 | tag, small
**What:** a red error message of a command that names you ("No items were found on player maz_35") gets your logo, although nobody sent it.
**Fix:** such messages are unwrapped before the check for lines the game makes itself. Comes with the next build.
**Checked again in:** -

Not a bug: `/spreadplayers` in an ocean can take minutes, because it tries up to 10,000 places for dry land and every one makes new land. Normal Minecraft does the same, only faster.
