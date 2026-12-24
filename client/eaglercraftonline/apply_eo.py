#!/usr/bin/env python3
"""Adds the shared Eaglercraft Online code (accounts, Regions, Realms, tag, menus) to a 26.2 project folder.
One copy of the code for all four 26.2 builds. Safe to run again: it always starts by checking its own marker.

Usage: python3 apply_eo.py <project folder> --update N [--port-label "..."] [--tag-built-in]
Every hook must be found, or it stops and names it: a build never silently misses one."""
import argparse, os, re, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ap = argparse.ArgumentParser()
ap.add_argument("root"); ap.add_argument("--update", required=True); ap.add_argument("--port-label", default=""); ap.add_argument("--tag-built-in", action="store_true"); ap.add_argument("--java-skin", action="store_true")
ap.add_argument("--mods-screen", default="", help="Java: how to open this version's own mod menu, given the screen p to go back to")
ap.add_argument("--title-mods", default="", help="label of a mods button beside Realms on the main menu (uses --mods-screen)")
A = ap.parse_args()
G = os.path.join(A.root, "game/src/main/java/")
MC, EA = G + "net/minecraft/", G + "net/lax1dude/eaglercraft/v1_8/"
PT = os.path.join(A.root, "platform-teavm/src/main/java/net/lax1dude/eaglercraft/v1_8/")
problems = []

def edit(path, *pairs):
    """pairs: (old, new) replaces the first match; old may be a compiled regex. Files keep their line endings."""
    with open(path, encoding="utf-8", newline="") as f:
        raw = f.read()
    crlf = "\r\n" in raw
    s = raw.replace("\r\n", "\n")
    for old, new in pairs:
        if isinstance(old, str):
            n = s.count(old)
            if n:
                s = s.replace(old, new, 1)
        else:
            s, n = old.subn(lambda m: m.expand(new) if "\\" in new else new, s, count=1)
        if not n:
            problems.append(os.path.relpath(path, A.root) + ": " + (old if isinstance(old, str) else old.pattern).strip().split("\n")[0][:110])
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.write(s.replace("\n", "\r\n") if crlf else s)

if "eaglercraftonline.EaglercraftOnline" in open(MC + "client/Minecraft.java", encoding="utf-8").read():
    hooked = True
else:
    hooked = False

# ---- the shared classes
dst = G + "eaglercraftonline/"
shutil.rmtree(dst, ignore_errors=True)
shutil.copytree(os.path.join(HERE, "java/eaglercraftonline"), dst)
p = dst + "EaglercraftOnlineBuild.java"
s = open(p, encoding="utf-8").read()
s = s.replace("@UPDATE@", A.update).replace("@PORT_LABEL@", A.port_label.replace('"', '\\"')).replace("@TAG_BUILT_IN@", "true" if A.tag_built_in else "false")
open(p, "w", encoding="utf-8").write(s)
if A.mods_screen:
    p = dst + "MenuWidgets.java"
    s = open(p, encoding="utf-8").read()
    assert "modsScreen = null;" in s
    open(p, "w", encoding="utf-8").write(s.replace("modsScreen = null;", "modsScreen = " + A.mods_screen + ";"))
for sub in ("font/chromium_logo.json", "textures/font/chromium_logo.png"):
    t = os.path.join(A.root, "game/src/main/resources/assets/minecraft", sub)
    os.makedirs(os.path.dirname(t), exist_ok=True)
    shutil.copyfile(os.path.join(HERE, "assets", os.path.basename(sub)), t)
if hooked:
    print("Eaglercraft Online: classes updated (hooks were already in)")
    sys.exit(0)

# ---- renderer: a depth-only clear kept the last color texture attached; when the sizes differ (any screen with the
#      player preview) the framebuffer is incomplete and the clear silently does nothing
edit(PT + "internal/webgl2/WebGL2CommandEncoder.java",
    ("		this.gl.framebufferTexture2D(target, WebGL2Const.GL_DEPTH_ATTACHMENT, WebGL2Const.GL_TEXTURE_2D, depth == null ? null : depth.id, depthMipLevel);\n	}\n",
     "		// let go of color textures an earlier pass left on this framebuffer: with a different size they make it incomplete\n"
     "		if (fbo == this.drawFbo) {\n"
     "			for (int i = colors.size(); i < this.eoColorsAttached; i++) {\n"
     "				this.gl.framebufferTexture2D(target, WebGL2Const.GL_COLOR_ATTACHMENT0 + i, WebGL2Const.GL_TEXTURE_2D, null, 0);\n"
     "			}\n"
     "			this.eoColorsAttached = colors.size();\n"
     "		}\n"
     "		this.gl.framebufferTexture2D(target, WebGL2Const.GL_DEPTH_ATTACHMENT, WebGL2Const.GL_TEXTURE_2D, depth == null ? null : depth.id, depthMipLevel);\n	}\n\n"
     "	private int eoColorsAttached;\n"))

# ---- a kicked player's connection was closed with its goodbye still queued: they never saw the reason
import glob
wpb = [f for f in glob.glob(A.root + "/*/src/main/java/net/lax1dude/eaglercraft/v1_8/**/WorkerPacketBridge.java", recursive=True)]
edit(wpb[0] if wpb else A.root + "/WorkerPacketBridge.java",
    (re.compile(r"(	public byte\[\] drainOutboundRaw\(\) \{\n)		if \(!channel\.isOpen\(\)\) \{\n			return null;\n		\}\n		try \{\n			channel\.flushOutbound\(\);\n"),
     r"\1" + "		try {\n			if (channel.isOpen()) channel.flushOutbound(); // closed: what is queued (the kick message) still goes out\n"))

# ---- closing a realm (or LAN) threw the host out too: the owner's id this compares with is never set in the browser
edit(MC + "client/server/IntegratedServer.java",
    ("         if (!player.getUUID().equals(this.uuid)) {\n", "         if (!player.getUUID().equals(this.uuid) && !this.isSingleplayerOwner(player.nameAndId())) {\n"))

# ---- Escape comes straight from the browser's key event. A screen that reads or writes a file while it closes can't wait
#      for it in there: the game froze for good (Options > Language, Escape). Only screens that go straight back into the
#      game close inside the event (locking the mouse needs that), everything else closes on the next frame.
#      Premade had this already, but with execute(), which runs at once on the game's own thread.
kb = open(MC + "client/KeyboardHandler.java", encoding="utf-8").read()
SCHED = "this.minecraft.schedule(this.minecraft.wrapRunnable(() -> this.keyPress(this.minecraft.getWindow().handle(), 1, escEvent)));"
if "escScreen" in kb:
    edit(MC + "client/KeyboardHandler.java",
        ("this.minecraft.execute(() -> this.keyPress(this.minecraft.getWindow().handle(), 1, escEvent));", SCHED))
else:
    edit(MC + "client/KeyboardHandler.java",
        (re.compile(r"setTrustedEscapeHandler\(\w+ ->\s*this\.keyPress\(window\.handle\(\), 1,\s*new KeyEvent\(InputConstants\.KEY_ESCAPE, 0, \w+\)\)\);"),
         "setTrustedEscapeHandler(mods -> {\n"
         "            net.minecraft.client.gui.screens.Screen escScreen = this.minecraft.gui.screen();\n"
         "            KeyEvent escEvent = new KeyEvent(InputConstants.KEY_ESCAPE, 0, mods);\n"
         "            if (escScreen == null || escScreen instanceof net.minecraft.client.gui.screens.PauseScreen\n"
         "                  || escScreen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen\n"
         "                  || escScreen instanceof net.minecraft.client.gui.screens.ChatScreen) {\n"
         "               this.keyPress(this.minecraft.getWindow().handle(), 1, escEvent);\n"
         "            } else {\n"
         "               " + SCHED + "\n"
         "            }\n"
         "         });"))

# ---- Realms: hub streams are LAN peers named "realm" + 11 digits
edit(EA + "sp/server/ServerWorkerProtocol.java",
    ('	public static final String LAN_DATA_PREFIX = "~!LAN:";', '	public static final String LAN_DATA_PREFIX = "~!LAN:";\n	/** LAN peers that are Realms players: "realm" + 11 digits (the hub\'s stream number). */\n	public static final String REALM_PEER_PREFIX = "realm";'))
edit(PT + "sp/internal/ClientPlatformSingleplayer.java",
    ("			if(channel.startsWith(ServerWorkerProtocol.LAN_DATA_PREFIX)) {\n",
     "			if(channel.startsWith(ServerWorkerProtocol.LAN_DATA_PREFIX + ServerWorkerProtocol.REALM_PEER_PREFIX)) {\n"
     "				eoRealmOut(channel.substring(ServerWorkerProtocol.LAN_DATA_PREFIX.length()), buf); // Realms: straight to the hub\n"
     "				return;\n"
     "			}\n"
     "			if(channel.startsWith(ServerWorkerProtocol.LAN_DATA_PREFIX)) {\n"),
    (re.compile(r"	private static class WorkerBinaryPacketHandlerImpl "),
     '	@JSBody(params = { "peer", "buf" }, script = "if(window.__eaglercraftOnlineRealmOut) window.__eaglercraftOnlineRealmOut(peer, buf);")\n'
     "	private static native void eoRealmOut(String peer, ArrayBuffer buf);\n\n	private static class WorkerBinaryPacketHandlerImpl "))
edit(EA + "sp/server/EaglerIntegratedServerWorker26.java",
    ("			if(pkt.gamemode == 255) {\n", "			String eoRealm = pkt.iceServers.isEmpty() ? \"\" : pkt.iceServers.get(0);\n			eaglercraftonline.RealmGuard.setOpen(pkt.gamemode != 255 && eoRealm.startsWith(\"realm:\"), eoRealm.equals(\"realm:1\"));\n			if(pkt.gamemode == 255) {\n"),
    ("			if(!bridge.isOpen()) {\n				bridge.close();\n", "			if(!bridge.isOpen()) {\n				if(entry.getKey().startsWith(ServerWorkerProtocol.REALM_PEER_PREFIX)) {\n					for(byte[] rest; (rest = bridge.drainOutboundRaw()) != null;) ServerPlatformSingleplayer.sendDataBatch(ServerWorkerProtocol.LAN_DATA_PREFIX + entry.getKey(), rest);\n					// nothing in it: tells the page that the server closed this realm player's connection\n					ServerPlatformSingleplayer.sendDataBatch(ServerWorkerProtocol.LAN_DATA_PREFIX + entry.getKey(), new byte[0]);\n				}\n				bridge.close();\n"))
edit(EA + "sp/SingleplayerServerController26.java",
    ("	private static void sendIPCPacket(IPCPacketBase packet) {", "	/** For Realms (eaglercraftonline.RealmHost). */\n	public static void eoSend(IPCPacketBase packet) {\n		sendIPCPacket(packet);\n	}\n\n	private static void sendIPCPacket(IPCPacketBase packet) {"),
    ("		float entityScale = mc.options.entityDistanceScaling().get().floatValue();\n", "		if(eaglercraftonline.RealmHost.isHosting()) {\n			render = Math.min(render, 6); // an open realm sends chunks to every player\n			simulation = Math.min(simulation, 6);\n		}\n		float entityScale = mc.options.entityDistanceScaling().get().floatValue();\n"),
    ("	public static void shutdownServer() {\n", "	public static void shutdownServer() {\n		eaglercraftonline.RealmHost.stop();\n"))

# ---- Realms: Secure Mode, bans and the host's name, in the integrated server
edit(MC + "server/network/ServerCommonPacketListenerImpl.java",
    ("   public void suspendFlushing() {", "   /** Joined from somewhere else (Realms or LAN), not the host playing in this browser. */\n   public boolean eoIsGuest() {\n      return this.connection.isRelayedLANConnection();\n   }\n\n   public void suspendFlushing() {"))
edit(MC + "server/network/ServerLoginPacketListenerImpl.java",
    ("      GameProfile singleplayerProfile = this.server.getSingleplayerProfile();\n",
     "      GameProfile singleplayerProfile = this.server.getSingleplayerProfile();\n"
     "      if (this.connection.isRelayedLANConnection() && eaglercraftonline.RealmGuard.isOpen()) { // Realms\n"
     "         Component eoRefused = singleplayerProfile != null && this.requestedUsername.equalsIgnoreCase(singleplayerProfile.name())\n"
     "            ? Component.literal(\"That's the host's name. Pick another name to join.\")\n"
     "            : eaglercraftonline.RealmGuard.refuse(this.server, this.requestedUsername);\n"
     "         if (eoRefused != null) {\n            this.disconnect(eoRefused);\n            return;\n         }\n      }\n"))
edit(MC + "server/players/PlayerList.java",
    ("      playerConnection.resumeFlushing();\n", "      playerConnection.resumeFlushing();\n      eaglercraftonline.RealmGuard.joined(player); // Realms Secure Mode\n"))
play = MC + "server/network/ServerGamePacketListenerImpl.java"
hooks = [
    ("         this.server.execute(chatHandler);\n",
     "         this.server.execute(() -> {\n"
     "            // Realms Secure Mode: /register and /login are handled here, never logged\n"
     "            if (isCommand ? eaglercraftonline.RealmGuard.onCommand(this, message) : eaglercraftonline.RealmGuard.onChat(this)) return;\n"
     "            chatHandler.run();\n         });\n"),
    (re.compile(r"(   public void onDisconnect\(final DisconnectionDetails details\) \{\n)"), r"\1      eaglercraftonline.RealmGuard.left(this.player);" + "\n"),
    (re.compile(r"(   @Override\n   public void tick\(\) \{\n)"), r"\1      eaglercraftonline.RealmGuard.tick(this);" + "\n"),
    (re.compile(r"(   public void handleMovePlayer\(final ServerboundMovePlayerPacket packet\) \{\n[^\n]*ensureRunningOnSameThread[^\n]*\n)"),
     r"\1      if (eaglercraftonline.RealmGuard.holdStill(this)) return; // Realms Secure Mode: stay put until logged in" + "\n"),
]
for h in ("PlayerInput", "MoveVehicle", "CustomCommandSuggestions", "PickItemFromEntity", "PickItemFromBlock", "RenameItem", "SetBeaconPacket", "SelectTrade", "PlayerAction", "UseItemOn", "UseItem", "TeleportToEntityPacket",
          "PaddleBoat", "SetCarriedItem", "Animate", "PlayerCommand", "Attack", "Interact", "SpectatorAction", "ClientCommand", "ContainerClick",
          "PlaceRecipe", "ContainerButtonClick", "SetCreativeModeSlot", "PlayerAbilities", "ContainerSlotStateChanged"):
    name = "SpectatorAction" if h == "SpectatorAction" else h
    hooks.append((re.compile(r"(   public void handle" + name + r"\(final [^\n]*\) \{\n(?:      ServerLevel level = [^\n]*\n)?[^\n]*ensureRunningOnSameThread[^\n]*\n)"),
                  r"\1      if (eaglercraftonline.RealmGuard.blocked(this.player)) return; // Realms Secure Mode: log in first" + "\n"))
edit(play, *hooks)

# ---- client: ticks, frames, chat, tag
edit(MC + "client/Minecraft.java",
    ("net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.runTick();\n", "net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.runTick();\n                     eaglercraftonline.EaglercraftOnline.frame(); // realm players' packets every frame\n"),
    (re.compile(r"(\n   public void tick\(\) \{\n)"), r"\1      eaglercraftonline.EaglercraftOnline.tick();" + "\n"))
# ---- the name can change in Edit Profile or Accounts; mods (and the tag) got the one from the start
edit(MC + "client/Minecraft.java",
    ("   public User getUser() {\n      return this.user;\n   }\n", "   private User eaglerUser;\n\n   public User getUser() {\n      if (net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isActive()) {\n         // the name can change in Edit Profile or Accounts: mods that ask who you are must not get the one from the start\n         net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.readIfNeeded();\n         String name = net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.getName();\n         if (name != null && !name.isEmpty() && !name.equals(this.user.getName())) {\n            if (this.eaglerUser == null || !name.equals(this.eaglerUser.getName())) {\n               this.eaglerUser = new User(name, net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(name), this.user.getAccessToken(), this.user.getXuid(), this.user.getClientId());\n            }\n            return this.eaglerUser;\n         }\n      }\n      return this.user;\n   }\n"))
edit(MC + "client/multiplayer/ClientPacketListener.java",
    ("         this.minecraft.gui.chatListener().handleSystemMessage(packet.content(), true);\n",
     "         if (eaglercraftonline.RealmHost.onSystemChat(packet.content())) return; // data for Players & Bans\n         this.minecraft.gui.chatListener().handleSystemMessage(packet.content(), true);\n"))
edit(MC + "client/gui/components/ChatComponent.java",
    (re.compile(r"(\n   public void addServerSystemMessage\(final Component message\) \{\n      this\.addMessage\()message"), r"\1eaglercraftonline.ChromiumTag.chat(message)"),
    (re.compile(r"(\n   public void addPlayerMessage\([^\n]*\{\n      this\.addMessage\()message"), r"\1eaglercraftonline.ChromiumTag.chat(message)"))
edit(MC + "client/multiplayer/chat/ChatListener.java", # the game knows who sent player chat
    ("            if (filterMask.isEmpty()) {\n", "            eaglercraftonline.ChromiumTag.sentBy(sender.name());\n            if (filterMask.isEmpty()) {\n"))
edit(MC + "client/gui/Hud.java", # the tab list also when I am alone in my world
    ("this.minecraft.isLocalServer() && this.minecraft.player.connection.getListedOnlinePlayers().size() <= 1", "this.minecraft.isLocalServer() && this.minecraft.player.connection.getListedOnlinePlayers().isEmpty()"))
edit(MC + "client/renderer/entity/LivingEntityRenderer.java", # my own name over my head in F5
    ("entity != minecraft.getCameraEntity()", "(entity != minecraft.getCameraEntity() || eaglercraftonline.ChromiumTag.ownHead(entity))"))
edit(MC + "client/gui/components/PlayerTabOverlay.java",
    (re.compile(r"(\n   public Component getNameForDisplay\(final PlayerInfo info\) \{\n)"),
     r"\1      return eaglercraftonline.ChromiumTag.tab(info.getProfile().name(), this.eoNameForDisplay(info));" + "\n   }\n\n   private Component eoNameForDisplay(final PlayerInfo info) {\n"))
edit(MC + "client/renderer/entity/EntityRenderer.java",
    (re.compile(r"(            state\.nameTag = (?!null)[^\n]*\n)"),
     r"\1" + "            if (entity instanceof net.minecraft.world.entity.player.Player eoPlayer) state.nameTag = eaglercraftonline.ChromiumTag.name(eoPlayer.getGameProfile().name(), state.nameTag);\n"))

# ---- menus
title = MC + "client/gui/screens/TitleScreen.java"
edit(title,
    (re.compile(r"      int numberOfButtons = this\.minecraft\.isDemo\(\) \? 2 : 3;\n.*?      this\.addRenderableWidget\(\n         new PlainTextButton\(\n            copyrightX,", re.S),
     "      // the same menu as every Eaglercraft Online version: Options... and Edit Profile, language and accessibility beside them\n"
     "      int eoRow = this.height / 4 + 48 + 72 + 12;\n"
     "      SpriteIconButton language = this.addRenderableWidget(CommonButtons.language(\n"
     "         20, b -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true));\n"
     "      language.setPosition(this.width / 2 - 124, eoRow);\n"
     "      this.addRenderableWidget(Button.builder(Component.translatable(\"menu.options\"), b -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, false)))\n"
     "         .bounds(this.width / 2 - 100, eoRow, 98, 20).build());\n"
     "      this.addRenderableWidget(Button.builder(Component.literal(\"Edit Profile\"), b -> this.minecraft.gui.setScreen(new net.lax1dude.eaglercraft.v1_8.profile.EaglerProfileScreen26(this)))\n"
     "         .bounds(this.width / 2 + 2, eoRow, 98, 20).build());\n"
     "      SpriteIconButton accessibility = this.addRenderableWidget(CommonButtons.accessibility(20, b -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true));\n"
     "      accessibility.setPosition(this.width / 2 + 104, eoRow);\n"
     "      this.addRenderableWidget(\n         new PlainTextButton(\n            copyrightX,"),
    ("      }).bounds(this.width / 2 - 100, var7 = topPos + spacing, 200, 20).tooltip(tooltip).build()).active = multiplayerAllowed;\n      return var7;\n",
     "      }).bounds(this.width / 2 - 100, var7 = topPos + spacing, 200, 20).tooltip(tooltip).build()).active = multiplayerAllowed;\n"
     "      this.addRenderableWidget(Button.builder(Component.literal(\"Realms\"), b -> this.minecraft.gui.setScreen(new eaglercraftonline.RealmsScreen(this)))\n"
     "         .bounds(this.width / 2 - 100, topPos + spacing * 2, 200, 20).build()).active = multiplayerAllowed;\n      return var7 + spacing;\n"),
    # everything after our own buttons were made (built-in mods) moves to Options > Mods and extras
    ("      // Keep the title screen cold.", "      this.eoOwn = new java.util.ArrayList<>(this.children());\n      // Keep the title screen cold."),
    ("   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n",
     "   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n      this.eoTidy();\n"),
    (re.compile(r"      if \(net\.lax1dude\.eaglercraft\.v1_8\.minecraft\.EaglerHosted\.isActive\(\)\) \{\n(?:(?!      \} else \{).*\n)*?      \} else \{\n         graphics\.text\(this\.font, versionString, 2, this\.height - 10, ARGB\.white\(widgetFade\)\);\n      \}\n"),
     "      String eoVersion = eaglercraftonline.EaglercraftOnlineBuild.versionLine();\n"
     "      String eoPort = eaglercraftonline.EaglercraftOnlineBuild.PORT_LABEL;\n"
     "      boolean eoNarrow = this.font.width(eoVersion) + this.font.width(COPYRIGHT_TEXT) > this.width - 8; // both lines don't fit side by side\n"
     "      int eoY = this.height - (eoNarrow ? 20 : 10);\n"
     "      graphics.text(this.font, eoVersion, 2, eoY, ARGB.white(widgetFade));\n"
     "      String eoName = net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.getName();\n"
     "      int eoAcc = this.height / 4 + 48 + 72 + 12 + 23;\n"
     "      boolean eoLow = eoAcc + 9 > eoY; // a low window: the account goes above the logo\n"
     "      int eoPortY = eoAcc + 9 > eoY - 10 ? 12 : eoY - 10; // the port line goes to the top left when it would be in the way\n"
     "      if (eoLow) eoAcc = eoPort.isEmpty() ? 14 : 21;\n"
     "      if (!eoPort.isEmpty()) graphics.text(this.font, eoPort, 2, eoPortY, 0xA0A0A0 | (int)(widgetFade * 255.0F) << 24);\n"
     "      graphics.centeredText(this.font, \"Current Account: \" + eoName, this.width / 2, eoAcc, 0xB070C0 | (int)(widgetFade * 255.0F) << 24);\n"),
    (re.compile(r"\n   private int getHorizontalPosition\("),
     "\n   private java.util.List<net.minecraft.client.gui.components.events.GuiEventListener> eoOwn;\n\n"
     "   private void eoTidy() {\n      if (this.eoOwn == null) return;\n"
     "      java.util.List<net.minecraft.client.gui.components.AbstractButton> extra = new java.util.ArrayList<>();\n"
     "      for (net.minecraft.client.gui.components.events.GuiEventListener w : new java.util.ArrayList<>(this.children())) {\n"
     "         if (this.eoOwn.contains(w)) continue;\n         if (w instanceof net.minecraft.client.gui.components.AbstractButton b) extra.add(b);\n         this.removeWidget(w);\n      }\n"
     "      this.eoOwn = null;\n      eaglercraftonline.MenuWidgets.collect(false, extra);\n   }\n\n   private int getHorizontalPosition("))
edit(MC + "client/gui/screens/PauseScreen.java",
    ("         helper.addChild(this.openScreenButton(MULTIPLAYER_OPTIONS, () -> new MultiplayerOptionsScreen(this)));\n",
     "         helper.addChild(browserIntegratedWorld\n            ? this.openScreenButton(Component.literal(\"Realms\"), () -> new eaglercraftonline.RealmHostScreen(this))\n            : this.openScreenButton(MULTIPLAYER_OPTIONS, () -> new MultiplayerOptionsScreen(this)));\n"),
    (re.compile(r"      if \(this\.showPauseMenu && net\.lax1dude\.eaglercraft\.v1_8\.minecraft\.EaglerHosted\.isActive\(\)\) \{\n         this\.addRenderableWidget\(new RelaySettingsLink\(this\)\);\n      \}\n"),
     "      this.eoOwn = new java.util.ArrayList<>(this.children());\n"),
    ("   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n",
     "   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n      this.eoTidy();\n"),
    ("   private void createPauseMenu() {\n",
     "   private java.util.List<net.minecraft.client.gui.components.events.GuiEventListener> eoOwn;\n\n"
     "   /** Buttons from built-in mods move to Options > Mods and extras. */\n   private void eoTidy() {\n      if (this.eoOwn == null) return;\n"
     "      java.util.List<net.minecraft.client.gui.components.AbstractButton> extra = new java.util.ArrayList<>();\n"
     "      for (net.minecraft.client.gui.components.events.GuiEventListener w : new java.util.ArrayList<>(this.children())) {\n"
     "         if (this.eoOwn.contains(w)) continue;\n         if (w instanceof net.minecraft.client.gui.components.AbstractButton b) extra.add(b);\n         this.removeWidget(w);\n      }\n"
     "      this.eoOwn = null;\n      eaglercraftonline.MenuWidgets.collect(true, extra);\n   }\n\n   private void createPauseMenu() {\n"))
edit(MC + "client/gui/screens/options/OptionsScreen.java",
    ("      helper.addChild(this.openScreenButton(CREDITS_AND_ATTRIBUTION, () -> new CreditsAndAttributionScreen(this)));\n",
     "      helper.addChild(this.openScreenButton(CREDITS_AND_ATTRIBUTION, () -> new CreditsAndAttributionScreen(this)));\n"
     "      boolean eoInWorld = this.minecraft.level != null;\n"
     "      if (eaglercraftonline.MenuWidgets.hasExtras(eoInWorld)) {\n         helper.addChild(this.openScreenButton(Component.literal(\"Mods and extras...\"), () -> new eaglercraftonline.MenuWidgets.ExtrasScreen(this, eoInWorld)));\n      }\n"))
edit(MC + "client/gui/screens/worldselection/SelectWorldScreen.java",
    ("         this.addRenderableWidget(new RelaySettingsLink(this));\n",
     "         Component eoJoin = Component.literal(\"Join a Realm\").withStyle(net.minecraft.ChatFormatting.UNDERLINE);\n"
     "         this.addRenderableWidget(new net.minecraft.client.gui.components.PlainTextButton(5, 5, this.font.width(eoJoin), 10, eoJoin,\n"
     "            b -> this.minecraft.gui.setScreen(new eaglercraftonline.RealmsScreen(this)), this.font));\n"))
join = MC + "client/gui/screens/multiplayer/JoinMultiplayerScreen.java"
edit(join,
    (re.compile(r"      this\.addRenderableWidget\(new RelaySettingsLink\(this, true\)\);\n(?:      if \(EagRuntime\.getPlatformAgent\(\)[^\n]*\n[^\n]*\n[^\n]*IsolatedAppLink[^\n]*\n      \}\n)?"),
     "      this.addRenderableWidget(new eaglercraftonline.RegionsScreen.Chip(this));\n"),
    (re.compile(r"Button\.builder\(CommonComponents\.GUI_BACK, button -> this\.onClose\(\)\)\.width\(74\)"), "Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(74)"),
    ("      this.layout.addTitleHeader(this.title, this.font);\n", "      // on a narrow window the title would run into the Regions button, so it is left out there\n      if (this.width >= 300 + this.font.width(this.title)) this.layout.addTitleHeader(this.title, this.font);\n"),
    (re.compile(r"   public void tick\(\) \{\n      super\.tick\(\);\n"), "   public void tick() {\n      super.tick();\n      this.serverSelectionList.eoTick(); // Top Servers show up as soon as the site answers\n"))
lst = MC + "client/gui/screens/multiplayer/ServerSelectionList.java"
src = open(lst, encoding="utf-8").read()
if "chromiumTopServers" in src:  # Premade Fabric already has pinned rows
    edit(lst,
        (re.compile(r"        java\.util\.List<String\[\]> list = chromium\.TopServers\.list\(\);\n        String key = chromium\.TopServers\.key\(list\);\n"),
         "        java.util.List<String[]> list = eaglercraftonline.EaglercraftOnlineNet.topServers();\n        StringBuilder k = new StringBuilder();\n        for (String[] s : list) k.append(s[0]).append('\\\\u0001').append(s[1]).append('\\\\u0002');\n        String key = k.toString();\n".replace("\\\\u", "\\\\\\\\u").replace("\\\\\\\\u", "\\\\u")),
        (re.compile(r"new ServerSelectionList\.TextHeader\(\n      Component\.literal\(\"Top Servers\"\)\.withStyle\(ChatFormatting\.GOLD, ChatFormatting\.BOLD\)\)"), "new ServerSelectionList.EoHeader(\"Top servers\", 0xFFFFC54A, \"Picked by Eaglercraft Online\")"),
        (re.compile(r"new ServerSelectionList\.TextHeader\(\n      Component\.literal\(\"Your Servers\"\)\.withStyle\(ChatFormatting\.GRAY\)\)"), "new ServerSelectionList.EoHeader(\"Your servers\", 0xFFE6E6E6, null)"),
        ("      if (!this.onlineServers.isEmpty()) {\n         entriesToAdd.add(this.yourServersHeader);\n      }\n",
         "      if (!this.chromiumTopServers.isEmpty()) {\n         ((ServerSelectionList.EoHeader)this.yourServersHeader).empty = this.onlineServers.isEmpty();\n         entriesToAdd.add(this.yourServersHeader);\n      }\n"),
        ("   private void refreshEntries() {\n", "   /** Every tick: picks up a changed Top Servers list. */\n   public void eoTick() {\n      String before = this.chromiumTopKey;\n      this.chromium$loadTopServers();\n      if (!java.util.Objects.equals(before, this.chromiumTopKey)) this.refreshEntries();\n   }\n\n   private void refreshEntries() {\n"),
        ("   public static class TextHeader extends ServerSelectionList.Entry {\n", open(os.path.join(HERE, "snippets/EoHeader.txt"), encoding="utf-8").read() + "\n   public static class TextHeader extends ServerSelectionList.Entry {\n"))
    s2 = open(lst, encoding="utf-8").read()
else:  # plain kit: the finished file from Premade Fabric (nothing else differs)
    shutil.copyfile(os.path.join(HERE, "snippets/ServerSelectionList.java"), lst)
    edit(join, *[(a, b) for a, b in [
        ("if (entry != null && !(entry instanceof ServerSelectionList.LANHeader)) {", "if (entry != null && !(entry instanceof ServerSelectionList.LANHeader) && !(entry instanceof ServerSelectionList.TextHeader) && !(entry instanceof ServerSelectionList.EoHeader)) {"),
        ("         if (entry instanceof ServerSelectionList.OnlineServerEntry) {\n            this.editButton.active", "         if (entry instanceof ServerSelectionList.OnlineServerEntry online && !online.isPinned()) {\n            this.editButton.active")]])
edit(join, *([("!(entry instanceof ServerSelectionList.TextHeader)", "!(entry instanceof ServerSelectionList.TextHeader) && !(entry instanceof ServerSelectionList.EoHeader)")] if "EoHeader" not in open(join, encoding="utf-8").read() else []))

# ---- Edit Profile: Sign in with Microsoft, the account's own name and skin, and a preview that follows the mouse
prof = EA + "profile/EaglerProfileScreen26.java"
edit(prof,
    ("		return Math.min(screenHeight / 6 + 168, screenHeight - 44);\n", "		return Math.min(screenHeight / 6 + 152, screenHeight - 46);\n"),
    (re.compile(r"(				\.bounds\(this\.width / 2 - 100, doneButtonY\(this\.height\), 200, 20\)\.build\(\)\);\n)"),
     r"\1" + "		this.addRenderableWidget(Button.builder(Component.literal(\"Sign in with Microsoft\"), btn -> {\n			safeProfile();\n			EaglerProfile.save();\n			this.minecraft.gui.setScreen(new eaglercraftonline.AccountsScreen(this));\n		}).bounds(this.width / 2 - 100, doneButtonY(this.height) + 24, 200, 20).build());\n"),
    (re.compile(r"(		this\.usernameField\.setValue\(usernameValue\);\n)"), r"		if(!eaglercraftonline.EaglercraftOnlineAccounts.isDefault()) this.usernameValue = EaglerProfile.getName(); // the account's name" + "\n" + r"\1" + "		this.usernameField.setEditable(eaglercraftonline.EaglercraftOnlineAccounts.isDefault());\n"),
    ("		// added last so the open overlay list renders above every other widget\n		this.skinDropdown =", "		if(eaglercraftonline.EaglercraftOnlineAccounts.skinLocked()) {\n			// the account in use brings its own skin\n			this.modelButton.visible = false;\n			this.skinDropdown = null;\n			this.addRenderableWidget(new StringWidget(x, y + 88, 140, 9, Component.literal(\"Uses your account's skin\"), this.font));\n			return;\n		}\n		// added last so the open overlay list renders above every other widget\n		this.skinDropdown ="),
    (re.compile(r"	public EaglerProfileScreen26\(Screen parent\) \{\n		super\([^\n]*\n"), "	public EaglerProfileScreen26(Screen parent) {\n		super(Component.translatableWithFallback(\"editProfile.title\", \"Edit Profile\"));\n"))
if A.java_skin:  # Premade Fabric's own extra: it asks mc-heads.net / minotar.net, so the other versions don't get it
    edit(prof,
        ("		this.addRenderableWidget(Button.builder(ADD_SKIN,", "		Component javaSkin = Component.literal(\"Java Skin\").withStyle(ChatFormatting.UNDERLINE).withStyle(s -> s.withColor(0xA0A0A0));\n		int javaSkinWidth = this.font.width(javaSkin);\n		this.addRenderableWidget(new PlainTextButton(x + 141 - javaSkinWidth, y + 66, javaSkinWidth, 10, javaSkin, btn -> {\n			safeProfile();\n			this.minecraft.gui.setScreen(new eaglercraftonline.JavaSkinScreen(this, slot -> {\n				this.selectedSlot = slot;\n				safeProfile();\n				EaglerProfile.save();\n			}));\n		}, this.font)).visible = !eaglercraftonline.EaglercraftOnlineAccounts.skinLocked();\n		this.addRenderableWidget(Button.builder(ADD_SKIN,"))
else:
    os.remove(dst + "JavaSkinScreen.java")
edit(EA + "profile/EaglerCapedSkinWidget26.java",
    ("	private float rotationY = 30.0F;\n", "	private float rotationY = 30.0F;\n	private boolean dragged; // follows the mouse until the player turns it by hand\n"),
    ("		float scale = FIT_SCALE * this.getHeight() / MODEL_HEIGHT;\n", "		if(!this.dragged) {\n			this.rotationY = Mth.clamp((mouseX - (this.getX() + this.getWidth() / 2.0F)) * 0.4F, -70.0F, 70.0F);\n			this.rotationX = Mth.clamp((mouseY - (this.getY() + this.getHeight() / 4.0F)) * -0.15F, -25.0F, 25.0F);\n		}\n		float scale = FIT_SCALE * this.getHeight() / MODEL_HEIGHT;\n"),
    ("	protected void onDrag(MouseButtonEvent event, double dx, double dy) {\n", "	protected void onDrag(MouseButtonEvent event, double dx, double dy) {\n		this.dragged = true;\n"))

# ---- small windows: nothing runs off the screen
edit(EA + "profile/EaglerDefaultUsernameNoteScreen.java",
    ("		int y = this.height / 6;\n", "		int y = this.height / 6;\n		this.shift = 0;\n"),
    ("	private void addCenteredLine(Component text, int y) {\n		int w = this.font.width(text);\n		this.addRenderableWidget(new StringWidget(this.width / 2 - w / 2, y, w, 9, text, this.font));\n",
     "	private int shift; // how far the lines moved down because one above them needed two rows\n\n"
     "	private void addCenteredLine(Component text, int y) {\n"
     "		boolean first = true;\n"
     "		for(net.minecraft.network.chat.FormattedText row : this.font.getSplitter().splitLines(text, this.width - 16, net.minecraft.network.chat.Style.EMPTY)) {\n"
     "			if(!first) this.shift += 10;\n"
     "			first = false;\n"
     "			Component line = Component.literal(row.getString().trim()).withStyle(text.getStyle());\n"
     "			int w = this.font.width(line);\n"
     "			this.addRenderableWidget(new StringWidget(this.width / 2 - w / 2, y + this.shift, w, 9, line, this.font));\n"
     "		}\n"))
edit(MC + "client/gui/components/SplashRenderer.java",
    ("      float textScale = textPhase * 100.0F / (textWidth + 32);\n",
     "      // a narrow window: a bit smaller, and moved in from the right edge, so long ones aren't cut off\n"
     "      float narrow = Mth.clamp((screenWidth - 320) / 110.0F, 0.0F, 1.0F);\n"
     "      float shrink = 0.7F + 0.3F * narrow;\n"
     "      float maxScale = 180.0F * shrink / (textWidth + 32);\n"
     "      float reach = (textWidth / 2.0F * 0.94F + 9.0F * 0.35F) * maxScale + 3.0F; // from its middle to its right end\n"
     "      float middle = Math.min(screenWidth / 2.0F + 123.0F, screenWidth - reach);\n"
     "      float textScale = textPhase * 100.0F * shrink / (textWidth + 32);\n"),
    ("         .translate(screenWidth / 2.0F + 123.0F, 69.0F)\n", "         .translate(middle, 69.0F + 5.0F * (1.0F - narrow))\n"))

# ---- Eaglercraft's own screens were plain black outside a world (Premade Fabric's compat mixin already draws the panorama)
if not os.path.isdir(G + "chromium/fabric"):
    for f in ("profile/EaglerProfileScreen26", "profile/EaglerCapeScreen26", "profile/EaglerImportExportScreen26",
              "sp/gui/EaglerLocalProgressScreen", "sp/gui/EaglerIntegratedServerBusyScreen", "sp/gui/EaglerIntegratedServerStartupScreen"):
        edit(EA + f + ".java", (re.compile(r"(public void extractBackground\([^)]*float (\w+)\) \{\n(?:\s*//[^\n]*\n)*)(\t\t)this\.extractMenuBackground\(graphics\);\n"),
            r"\1\3if(this.minecraft.level == null) this.extractPanorama(graphics, \2);" + "\n" + r"\3else this.extractMenuBackground(graphics);" + "\n"))

# ---- only Premade Fabric has other mods' buttons to tidy away; elsewhere the version's own buttons are added after ours
if not os.path.isdir(G + "chromium/fabric"):
    for f in ("TitleScreen.java", "PauseScreen.java"):
        edit(MC + "client/gui/screens/" + f, ("      this.eoTidy();\n", ""))
if A.title_mods:
    edit(title, ("         .bounds(this.width / 2 - 100, topPos + spacing * 2, 200, 20).build()).active = multiplayerAllowed;\n",
        "         .bounds(this.width / 2 - 100, topPos + spacing * 2, 98, 20).build()).active = multiplayerAllowed;\n"
        "      this.addRenderableWidget(Button.builder(Component.literal(\"" + A.title_mods + "\"), b -> {\n"
        "         Screen s = eaglercraftonline.MenuWidgets.modsScreen.apply(this);\n"
        "         if (s != null) this.minecraft.gui.setScreen(s);\n"
        "      }).bounds(this.width / 2 + 2, topPos + spacing * 2, 98, 20).build());\n"))

if problems:
    print("Eaglercraft Online: %d hook(s) didn't fit this source:" % len(problems))
    for x in problems:
        print("  - " + x)
    sys.exit(1)
import subprocess
if subprocess.run([sys.executable, "-I", os.path.join(HERE, "relay_fix.py"), A.root]).returncode:
    sys.exit(1)
print("Eaglercraft Online: all hooks in, U" + A.update)
