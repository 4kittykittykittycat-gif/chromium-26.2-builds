# 26.4 checks

The lines of Common-Bugs.md. "passed" means seen in the finished HTML. The number is the build (commit) it was seen in.
Filled in while testing; the last column says what only maz_35 can check.

| Part | Line | Result | Build |
| --- | --- | --- | --- |
| 1 Mouse | M1 Escape while playing | passed | e2f39460 (U14) |
| 1 Mouse | M2 Back to Game right away | passed | e2f39460 (U14) |
| 1 Mouse | M3 Escape and back 20 times | passed | e2f39460 (U14) |
| 1 Mouse | M4 inventory and chat 25 times | passed | e2f39460 (U14) |
| 1 Mouse | M5 die and respawn | passed | e2f39460 (U14) |
| 1 Mouse | M6 switch the tab and return | passed | e2f39460 (U14) |
| 1 Mouse | M7 let go of W inside the inventory | passed | e2f39460 (U14) |
| 1 Mouse | M8 fullscreen in and out | passed | e2f39460 (U14) |
| 1 Mouse | M9 change dimension, kicked: mouse free, one click locks | passed | e2f39460 (U14) |
| 1 Mouse | M10 lock refused: "Click to keep playing", asks only once | passed | e2f39460 (U14) |
| 1 Mouse | M11 no raw mouse movement | passed | e2f39460 (U14) |
| 1 Mouse | M12 slow and fast turn the same | passed; how it feels, and 125/150 % scaling: maz_35 has to test | e2f39460 (U14) |
| 1 Mouse | M13 clicks, scroll one slot per notch | passed | e2f39460 (U14) |
| 2 Keyboard | no stuck keys | passed | e2f39460 (U14) |
| 2 Keyboard | leaving while in a world asks first | passed | e2f39460 (U14) |
| 2 Keyboard | F1, F3, F5, Tab, Space, Backspace, arrows stay in the game | passed | e2f39460 (U14) |
| 2 Keyboard | copy and paste in chat, accents | passed | e2f39460 (U14) |
| 2 Keyboard | other keyboard layouts | maz_35 has to test | - |
| 2 Keyboard | keyboard works right after loading | passed | e2f39460 (U14) |
| 2 Keyboard | inside the launcher's frame | maz_35 has to test | - |
| 3 Worlds | saves by itself (every 30 s) | passed | e2f39460 (U14) |
| 3 Worlds | tab closed without saving | passed | e2f39460 (U14) |
| 3 Worlds | browser killed in the middle of Save and Quit | passed: the world opens, only the last 2 seconds can be missing | e2f39460 (U14) |
| 3 Worlds | inventory, position, Nether, End kept | passed | e2f39460 (U14) |
| 3 Worlds | storage nearly full, storage blocked: warnings | passed | 795837d7 |
| 3 Worlds | same world in two tabs: refused | passed | e2f39460 (U14) |
| 3 Worlds | export and import | passed | 9344b50c |
| 3 Worlds | chunks come back right after going away | passed, after 264-30 | e2f39460 (U14) |
| 3 Worlds | broken world: error screen, game still starts | passed | e2806c72 |
| 3 Worlds | own storage names | passed | e2f39460 (U14) |
| 4 Crashes | starts again and again with saved settings | passed | e2f39460 (U14) |
| 4 Crashes | damaged settings | passed | e2f39460 (U14) |
| 4 Crashes | graphics lost: message, world fine after reopening | passed | e2f39460 (U14) |
| 4 Crashes | tab in the background for 10 minutes | passed | e2f39460 (U14) |
| 4 Crashes | no memory leak in 45 varied minutes | passed: 532 to 523 MB | e2f39460 (U14) |
| 4 Crashes | out of memory | passed, after 264-31 | e2f39460 (U14) |
| 4 Crashes | world server crash: back to the menu | passed | e2806c72 |
| 4 Crashes | broken packs | passed | e2f39460 (U14) |
| 4 Crashes | browser too old | not tested | - |
| 5 Looks | chunks, light over borders, water, glass | passed | e2f39460 (U14) |
| 5 Looks | signs, chests, banners, beds, skulls, frames, all mobs | passed | e2f39460 (U14) |
| 5 Looks | skins, both arm sizes, elytra | passed | e2f39460 (U14), elytra 9344b50c |
| 5 Looks | sky, rain, snow, clouds, crosshair | passed | 9344b50c |
| 5 Looks | particles, glow, colors | passed | e2f39460 (U14) |
| 5 Looks | 320x240, 500x480, 800x300: nothing cut off | passed | e2f39460 (U14) |
| 6 Sound | sound is on after the first click | passed | e2f39460 (U14) |
| 6 Sound | crackling, volume, quiet in the background | maz_35 has to test (no speakers here) | - |
| 7 Rules | give, summon, tp, effect, gamemode, tab completion | passed | e2f39460 (U14) |
| 7 Rules | recipe book, advancements, trading, books, command blocks, potions, fireballs, TNT, shields | passed, after 264-34 | e2f39460 (U14) |
| 7 Rules | water flows, crops grow, animals walk | passed | e2f39460 (U14) |
| 7 Rules | 20 ticks a second | passed; right after loading a world it is slower on weak machines (264-18) | e2f39460 (U14) |
| 8 Online | wrong address, kicked, closed: clear messages | passed | e2f39460 (U14) |
| 8 Online | the server sees 26.4 | passed | e2f39460 (U14) |
| 8 Online | in and out 10 times, nothing left over | passed | e2f39460 (U14) |
| 8 Online | server packs: yes, no, failed download | passed | e2f39460 (U14) |
| 8 Online | online-mode login 10 of 10 | passed | e2f39460 (U14) |
| 8 Online | Close Realm keeps the host in | passed | e2f39460 (U14) |
| 8 Online | Chromium tag: every chat format, tab list, over heads, singleplayer, no account | passed, after 264-37 | e2f39460 (U14) |
| 3 Worlds | the world never stops answering after a teleport | passed, after 264-38 | e2f39460 (U14) |
| 5 Looks | ground changed while it loads is not black | passed, after 264-35 | e2f39460 (U14) |
| 8 Online | Secure Mode corrections stay few | not measured (a guest that may not walk is put back, nothing worse seen) | - |
| 9 Speed | FPS on a real computer | maz_35 has to test | - |
| 9 Speed | defaults for a weak laptop | passed | e2f39460 (U14) |
