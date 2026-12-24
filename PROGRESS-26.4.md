# 26.4 progress

Base: 26.4 U4 (`0f2cf86` of the old repo), first commit here. Ours is U5 and up.
Output: branch `builds-26.4`, folder `26.4`. The unchanged base build is in folder `unchanged`, to compare with.

What we added to 26.2 (compared with the 26.2 U1 base) and where it is in 26.4. `code` = moved over, `ok` = played in the final HTML.

| What | code | ok | Notes for 26.4 |
| --- | --- | --- | --- |
| Realms list, Join with Code | x | U14 | classes in `eaglercraftonline/` (game sources), new drawing calls (no mouse/time arguments) |
| Host a realm from the pause menu (Private, Public) | x | U14 | Options and Realms side by side, World Options below |
| Realm players' packets in the integrated server | x | U14 | same hooks fit |
| Secure Mode, 3 wrong passwords, host's name refused | x | U14 | also blocks punching, sign and book editing (26.4 split "swing" into "punch") |
| Players & Bans | x | U14 | |
| "1 try left" | x | U14 | |
| Regions, Custom Wisp | x | U14 | |
| Top servers, Your servers | x | U14 | redone on 26.4's own server list |
| No outside relays | x | U14 | new: the base came with two (Heroku, deev.is). Java addresses now use the Wisp region |
| Tag in chat, tab list, over heads | x | U14 | |
| Edit Profile: Sign in with Microsoft, accounts, launcher link | x | U14 | |
| Edit Profile: Java Skin, preview follows the mouse | x | U14 | the screen and its error; the skin sites can't be reached from here: maz_35 has to try one name |
| Name follows Edit Profile / account everywhere | x | U14 | |
| Clean main menu, version line, Current Account | x | U14 | |
| Clean pause menu | x | U14 | friends, report, feedback icons are gone |
| Panorama behind every screen | base | U14 | 26.4 U4 already had it |
| Small windows: splash, Default Username text, Realms texts | x | U14 | |
| Escape on a screen that saves (Language) froze the game | base | U14 | 26.4 fixed it its own way (queued) |
| Kicked players see why | x | U14 | |
| Close Realm keeps the host in | x | U14 | |
| Player preview: depth clear with a leftover color texture | base | U14 | 26.4's framebuffer pool never leaves one |
| Mods and extras screen | - | | no mods in 26.4, left out |
| Own storage names | x | U14 | `v264_worlds`, `v264_resourcePacks`, `_eaglercraftX_264`; crash report keys too |
| Compiler B-056 (numbers, boats) | x | U14 | on top of 26.4's own fixes (native Math, arraycopy) |
| Compiler B-057, B-058, B-060, B-061 | x | U14 | marked tested in chromium-1.20; same package as 26.2 U5 |
| World pictures in the world list | x | U14 | new: never worked in a browser |
