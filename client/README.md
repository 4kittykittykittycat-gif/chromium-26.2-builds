# OneClient for Eaglercraft 26.2 (U1)

A native port of [Polyfrost's OneClient](https://github.com/Polyfrost/OneClient) and the features of its 26.2 Fabric
mod bundles, built straight into the Eaglercraft 26.2 client: no Fabric, no Kotlin, no Compose. One build gives one
HTML file.

## What's in it

**Main menu.** This is the OneClient title screen: panorama with blur and blue glow, the OneClient logo and wordmark,
glass buttons for Singleplayer, Multiplayer, Settings and Mods, and window controls (vanilla menu, fullscreen,
quit/credits). Eaglercraft's profile, language and accessibility buttons sit top left. The vanilla menu is one
click away, and so is the way back. Under the hood the vanilla buttons are hidden and pressed by the OneClient
ones, so all of Eaglercraft's singleplayer-worker and multiplayer logic runs unchanged.

**First launch.** OneConfig's setup: pick which kinds of mods to turn on and a theme. Re-run it from Profiles.

**Mods menu** (the Mods button, the OneClient button on the pause menu, or **Right Shift** in game). The
OneConfig window: Polyfrosted Dark/Light, Catppuccin and Nord themes with a custom accent, categories, favourites,
search, mod cards with on/off switches, and a two-column settings page per mod (switches, sliders, dropdowns,
colour picker, keybinds, text). **Profiles** keep separate sets of settings. Everything is saved in browser storage.

**HUD editor** (sidebar, Edit HUD). Drag to move, scroll to resize, right-click for settings, arrow keys to
nudge. Elements snap to the screen edges, the centre and each other, with guide lines.

| Bundle | Ported here |
|---|---|
| HUD | EvergreenHUD (FPS, CPS, Coordinates, Direction, Ping, Clock, Speed, Server, Day, Biome, Combo, Reach, Rotation, Light, Game Time, Play Time, Saturation, Entities, Block Above, Memory, Keystrokes), ukus Armor HUD, AppleSkin, Detail Armor Bar, Better Mount HUD, VanillaHUD |
| PvP | PolySprint, PolyCrosshair, PolyHitbox, Freelook, BehindYou, ShakeTweaks (no hurt cam) |
| QoL | Zoomify, Chatting (timestamps, chat heads, compact duplicates), ChatBlock, No Chat Restrictions, Controlling and Searchables (key bind search), Smooth Scrolling, Tooltip Scroll, ShulkerBoxTooltip, Numerical Enchantments, Confirm Disconnect, Confirm Reset Keys, Effect Timer Plus, Status Effect Bars |
| Visual | PolyTime, PolyWeather, PolyBlur, PolyNametag, Gamma Utils, DamageTint, OverflowParticles, OverflowAnimations, ItemPhysic Lite, Dropped Item Tweaks, WaveyCapes, Mount Opacity, VignetteTweaks, OverlayTweaks, RenderTweaks, FOV Changer, Better Night Vision, Block Highlight |
| Utility | AutoText, Jade, Simple Nick Hider, Hypixel AutoTip |

**Not ported.** Some bundle mods can't run in a browser: they need native code, threads or desktop OpenGL, or they
fix desktop-only problems. These include Sodium, Iris and the shader packs, C2ME, Lithium, ModernFix, spark, Simple
Voice Chat, Flashback, Controlify, the Windows/macOS fixes and the Skyblock bundle. Others aren't done yet:
BetterStats, Color Saturation, CrashPatch (Eaglercraft has its own crash screen), Loot Beams, Waypoints, Skin Layers
3D, LambDynamicLights, EMF/ETF and the other resource-pack feature mods.

## Layout

```
client/java/eagler/oneclient/   the client (plain Java, TeaVM-safe)
client/resources/               textures rendered from OneClient's SVGs (client/tools/render_assets.py)
client/patch/apply_oneclient.py copies the client into a workspace and inserts its hooks
client/tools/fetch_sounds.py    downloads the game's sounds from Mojang at build time
.github/workflows/build-oneclient.yml   the one build
```

## Building

GitHub Actions (`Build OneClient (Eaglercraft 26.2 U1)`):
- a push to `client/` runs a compile check.
- **Run workflow** builds the playable HTML and publishes it as a pre-release. The three TeaVM links (client,
  mesh worker, server worker) each run on their own runner so they fit a private repo's 7 GB machines; a rerun
  reuses links whose sources haven't changed.

Locally (Java 17 and 25, Node 20+, about 16 GB RAM):

```sh
git clone https://github.com/kingjoeishere/Eaglercraft-26.2-Workspace workspace
git -C workspace checkout f73bff91f0f0840bc958c09ab536dbba1e146b2e
python3 client/patch/apply_oneclient.py workspace
cd workspace && ./gradlew :game:compileJava
# sounds + HTML: see the workflow steps
```

The hooks are anchored on exact source text, so a different workspace version fails at the patch step and
never compiles into something half-patched.

## Credits and license

OneClient, OneConfig and the ported mods are by Polyfrost and their authors, under GPL-3.0 and the other licenses
listed in each mod's repository. The menu artwork in `client/resources` is rendered from Polyfrost/OneClient's
assets. This port is GPL-3.0. Eaglercraft 26.2 is by o_xer, building on lax1dude's Eaglercraft. Minecraft is
Mojang's.
