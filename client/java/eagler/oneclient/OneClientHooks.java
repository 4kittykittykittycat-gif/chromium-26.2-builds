package eagler.oneclient;

import eagler.oneclient.config.OCConfig;
import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudRenderer;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * Every call the patched game code makes into OneClient goes through here (see
 * client/patch/apply_oneclient.py for where each one is inserted). Each hook is defensive: a
 * OneClient bug must never take the game down with it.
 */
public final class OneClientHooks {
   private static boolean failedOnce;

   private OneClientHooks() {
   }

   private static void fail(final String where, final Throwable t) {
      if (!failedOnce) {
         failedOnce = true;
         System.err.println("[OneClient] hook " + where + " failed: " + t);
         t.printStackTrace();
      }
   }

   // ------------------------------------------------------------------ lifecycle

   /** Minecraft.tick, right after the GUI ticks. */
   public static void onClientTick(final Minecraft mc) {
      try {
         OneClient.init();
         List<Module> modules = OneClient.modules();
         for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            if (m.on()) m.tick(mc);
         }
         if (mc.gui.screen() == null || (mc.level != null && mc.gui.hud != null && (mc.gui.hud.getGuiTicks() % 40) == 0)) {
            OCConfig.flush();
         }
      } catch (Throwable t) {
         fail("tick", t);
      }
   }

   /** Gui.setScreen: releases hold keys so zoom/freelook never stick when a menu opens. */
   public static void onSetScreen(final Screen screen) {
      try {
         if (!OneClient.ready()) return;
         if (screen != null) {
            for (Module m : OneClient.modules()) {
               for (Setting s : m.settings()) {
                  if (s instanceof Setting.Key) {
                     Setting.Key k = (Setting.Key)s;
                     if (k.down) {
                        k.down = false;
                        m.onKey(Minecraft.getInstance(), k.get(), false);
                     }
                  }
               }
            }
         }
         OCConfig.flush();
      } catch (Throwable t) {
         fail("setScreen", t);
      }
   }

   // ------------------------------------------------------------------ input

   /**
    * KeyboardHandler.keyPress, for keys pressed or released while no menu is open.
    * Returns true to stop vanilla from also acting on the press.
    */
   public static boolean onKey(final KeyEvent event, final int action) {
      try {
         OneClient.init();
         int key = event.key();
         if (action == 2) return isBound(key); // key repeat: swallow if it's ours
         boolean pressed = action == 1;
         Minecraft mc = Minecraft.getInstance();
         boolean consumed = false;
         for (Module m : OneClient.modules()) {
            for (Setting s : m.settings()) {
               if (s instanceof Setting.Key && ((Setting.Key)s).get() == key) ((Setting.Key)s).down = pressed;
            }
            if (m.onKey(mc, key, pressed)) consumed = true;
         }
         return consumed && pressed;
      } catch (Throwable t) {
         fail("key", t);
         return false;
      }
   }

   private static boolean isBound(final int key) {
      for (Module m : OneClient.modules()) {
         for (Setting s : m.settings()) {
            if (s instanceof Setting.Key && ((Setting.Key)s).get() == key && m.on()) return true;
         }
      }
      return false;
   }

   /** MouseHandler.onButton. */
   public static void onMouseButton(final int button, final boolean pressed, final boolean inGame) {
      try {
         if (pressed && OneClient.cps != null) OneClient.cps.click(button);
      } catch (Throwable t) {
         fail("mouse", t);
      }
   }

   /** MouseHandler.onScroll in game. Returns true when zoom used the scroll. */
   public static boolean onScroll(final double dy) {
      try {
         return OneClient.zoom != null && OneClient.zoom.scroll(dy);
      } catch (Throwable t) {
         fail("scroll", t);
         return false;
      }
   }

   /** Mouse look multiplier (zoom lowers sensitivity). */
   public static double turnScale() {
      try {
         return OneClient.zoom != null ? OneClient.zoom.sensitivityScale() : 1.0;
      } catch (Throwable t) {
         fail("turnScale", t);
         return 1.0;
      }
   }

   /** MouseHandler.turnPlayer. Returns true when freelook took the mouse movement. */
   public static boolean onTurn(final double dx, final double dy) {
      try {
         return OneClient.freelook != null && OneClient.freelook.turn(dx, dy);
      } catch (Throwable t) {
         fail("turn", t);
         return false;
      }
   }

   // ------------------------------------------------------------------ camera / world

   /** Camera.calculateFov. */
   public static float modifyFov(final float fov, final float partialTicks) {
      try {
         return OneClient.zoom != null ? OneClient.zoom.modifyFov(fov) : fov;
      } catch (Throwable t) {
         fail("fov", t);
         return fov;
      }
   }

   public static float cameraYaw(final Entity entity, final float yaw) {
      return OneClient.freelook != null && OneClient.freelook.active() && entity == Minecraft.getInstance().player ? OneClient.freelook.yaw() : yaw;
   }

   public static float cameraPitch(final Entity entity, final float pitch) {
      return OneClient.freelook != null && OneClient.freelook.active() && entity == Minecraft.getInstance().player ? OneClient.freelook.pitch() : pitch;
   }

   /** LightmapRenderStateExtractor: the brightness (gamma) option. */
   public static float gamma(final float vanilla) {
      try {
         return OneClient.fullbright != null && OneClient.fullbright.on() ? OneClient.fullbright.gamma(vanilla) : vanilla;
      } catch (Throwable t) {
         fail("gamma", t);
         return vanilla;
      }
   }

   /** LightmapRenderStateExtractor: true to light everything like night vision. */
   public static boolean nightVision() {
      return OneClient.fullbright != null && OneClient.fullbright.on() && OneClient.fullbright.nightVision();
   }

   /** ClientClockManager.getTotalTicks: PolyTime's client-side time of day. */
   public static long clockTicks(final long ticks) {
      try {
         return OneClient.time != null && OneClient.time.on() ? OneClient.time.override(ticks) : ticks;
      } catch (Throwable t) {
         fail("clock", t);
         return ticks;
      }
   }

   /** GameRenderer.bobHurt: true to skip the damage camera shake. */
   public static boolean skipHurtShake() {
      return OneClient.noHurtCam != null && OneClient.noHurtCam.on();
   }

   /** ChatComponent.addMessage: timestamps and other Chatting tweaks. */
   public static Component chatMessage(Component message) {
      try {
         if (on(OneClient.nickHider)) message = OneClient.nickHider.replace(message);
         return OneClient.chatting != null && OneClient.chatting.on() ? OneClient.chatting.decorate(message) : message;
      } catch (Throwable t) {
         fail("chat", t);
         return message;
      }
   }

   // ------------------------------------------------------------------ HUD

   /** Hud.extractRenderState, after the vanilla HUD layers (only while the HUD is shown). */
   public static void onHud(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
      try {
         OneClient.init();
         HudRenderer.render(graphics, Minecraft.getInstance());
      } catch (Throwable t) {
         fail("hud", t);
      }
   }

   /** Hud.extractCrosshair. Returns true when OneClient drew (or hid) the crosshair. */
   public static boolean onCrosshair(final GuiGraphicsExtractor graphics) {
      try {
         return OneClient.crosshair != null && OneClient.crosshair.on() && OneClient.crosshair.render(graphics, Minecraft.getInstance());
      } catch (Throwable t) {
         fail("crosshair", t);
         return false;
      }
   }

   /** Hud.extractEffects: true to hide the vanilla effect icons (the Potion HUD replaces them). */
   public static boolean hideVanillaEffects() {
      return eagler.oneclient.mods.hud.PotionHud.hidesVanilla();
   }

   // ------------------------------------------------------------------ bundle mods (#3)

   private static boolean on(final Module m) {
      return m != null && m.on();
   }

   public static boolean showOwnNametag() { return on(OneClient.nametag) && OneClient.nametag.showOwn.get(); }
   public static int nametagBackground(final int v) { return on(OneClient.nametag) ? OneClient.nametag.background(v) : v; }
   public static boolean nametagShadow() { return on(OneClient.nametag) && OneClient.nametag.shadow.get(); }
   public static boolean hitboxesForced() { return on(OneClient.hitbox); }
   public static boolean hitboxShow(final Entity e) { return OneClient.hitbox == null || OneClient.hitbox.show(e); }
   public static int hitboxColor(final Entity e, final int v) { return OneClient.hitbox == null ? v : OneClient.hitbox.color(e, v); }
   public static boolean hitboxEye() { return !on(OneClient.hitbox) || OneClient.hitbox.eyeLine.get(); }
   public static boolean hitboxLook() { return !on(OneClient.hitbox) || OneClient.hitbox.lookVector.get(); }
   public static int menuBlur(final int v) { return on(OneClient.blur) ? OneClient.blur.strength.getI() : v; }
   public static boolean blockParticle(final net.minecraft.core.particles.ParticleOptions o) {
      try { return OneClient.particles != null && OneClient.particles.block(o); } catch (Throwable t) { return false; }
   }
   public static float armHeight(final float v) { return on(OneClient.animations) && OneClient.animations.noCooldown.get() ? 0.0F : v; }
   public static void heldItem(final com.mojang.blaze3d.vertex.PoseStack ps, final int invert) {
      if (!on(OneClient.animations)) return;
      eagler.oneclient.mods.OverflowAnimations a = OneClient.animations;
      ps.translate(invert * a.itemX.getF(), a.itemY.getF(), a.itemZ.getF());
      float s = a.itemScale.getF();
      if (s != 1.0F) ps.scale(s, s, s);
   }
   public static float sneakLerp() { return on(OneClient.animations) && OneClient.animations.instantSneak.get() ? 1.0F : 0.5F; }
   public static boolean hideScoreNumbers() { return on(OneClient.vanillaHud) && OneClient.vanillaHud.hideScoreNumbers.get(); }
   public static boolean hideScoreboard() { return on(OneClient.vanillaHud) && OneClient.vanillaHud.hideScoreboard.get(); }
   public static float titleScale() { return on(OneClient.vanillaHud) ? OneClient.vanillaHud.titleScale.getF() : 1.0F; }
   public static boolean hideActionBar() { return on(OneClient.vanillaHud) && OneClient.vanillaHud.hideActionBar.get(); }
   public static boolean hideBossBar() { return on(OneClient.vanillaHud) && OneClient.vanillaHud.hideBossBar.get(); }
   public static boolean itemPhysics() { return on(OneClient.itemPhysic); }
   public static void cape(final net.minecraft.client.renderer.entity.state.AvatarRenderState s) {
      try { if (on(OneClient.capes)) OneClient.capes.apply(s); } catch (Throwable t) { fail("cape", t); }
   }
   public static boolean hideEntity(final Entity e) { return OneClient.mountOpacity != null && OneClient.mountOpacity.hide(e); }
   public static boolean hideVignette() { return on(OneClient.vignette); }
   public static boolean hidePumpkin() { return on(OneClient.overlays) && OneClient.overlays.hidePumpkin.get(); }
   public static boolean hideFreeze() { return on(OneClient.overlays) && OneClient.overlays.hideFreeze.get(); }
   public static float fireOffset() { return on(OneClient.overlays) ? OneClient.overlays.fireHeight.getF() : 0.0F; }
   public static boolean noFog() { return on(OneClient.renderTweaks) && OneClient.renderTweaks.noFog.get(); }
   public static boolean noNausea() { return on(OneClient.renderTweaks) && OneClient.renderTweaks.noNausea.get(); }
   public static void foodOverlay(final GuiGraphicsExtractor g, final net.minecraft.world.entity.player.Player p, final int y, final int xRight) {
      try { if (on(OneClient.appleSkin)) OneClient.appleSkin.render(g, p, y, xRight); } catch (Throwable t) { fail("appleskin", t); }
   }
   public static void armorOverlay(final GuiGraphicsExtractor g, final net.minecraft.world.entity.player.Player p, final int y, final int xLeft) {
      try { if (on(OneClient.armorBar)) OneClient.armorBar.render(g, p, y, xLeft); } catch (Throwable t) { fail("armorbar", t); }
   }
   public static boolean foodWhileRiding() { return on(OneClient.mountHud); }
   public static int mountHealthOffset() { return on(OneClient.mountHud) ? 10 : 0; }
   public static int tooltipScrollY(final int h, final int screenH) {
      eagler.oneclient.mods.TooltipScroll ts = OneClient.tooltipScroll;
      if (!on(ts)) return 0;
      long now = System.currentTimeMillis();
      if (now - ts.lastShown > 250) ts.offset = 0;
      ts.lastShown = now;
      int max = Math.max(0, h - screenH + 16);
      ts.offset = Math.max(-max, Math.min(max, ts.offset));
      return ts.offset;
   }
   public static boolean tooltipScroll(final double dy) {
      eagler.oneclient.mods.TooltipScroll ts = OneClient.tooltipScroll;
      if (!on(ts) || System.currentTimeMillis() - ts.lastShown > 100) return false;
      ts.offset += (int)Math.signum(dy) * ts.speed.getI();
      return true;
   }
   public static double smoothScroll(final Object list, final double v) {
      return on(OneClient.smoothScroll) ? OneClient.smoothScroll.value(list, v) : v;
   }
   public static boolean controlling() { return on(OneClient.controlling); }
   public static boolean noChatRestrictions() { return on(OneClient.noChatRestrictions); }
   public static boolean compactChat() { return OneClient.chatting != null && OneClient.chatting.on() && OneClient.chatting.compact.get(); }
   public static boolean chatBlocked(final Component c) {
      try { return on(OneClient.chatBlock) && OneClient.chatBlock.blocked(c.getString()); } catch (Throwable t) { return false; }
   }
   public static void onAttack(final net.minecraft.world.entity.player.Player p, final Entity target) {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (OneClient.particles != null) OneClient.particles.onAttack(mc, target);
         if (OneClient.combo != null) OneClient.combo.hit();
         if (OneClient.reach != null) OneClient.reach.hit(p, target);
      } catch (Throwable t) {
         fail("attack", t);
      }
   }

   // ------------------------------------------------------------------ more bundle mods

   public static boolean confirmDisconnect(final net.minecraft.client.gui.screens.Screen pause) {
      if (!on(OneClient.confirmDisconnect)) return false;
      final Minecraft mc = Minecraft.getInstance();
      mc.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(yes -> {
         if (yes) {
            mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
         } else {
            mc.gui.setScreen(pause);
         }
      }, Component.literal("Disconnect?"), Component.literal(mc.isLocalServer() ? "Save and quit to the title screen?" : "Leave this server?")));
      return true;
   }

   public static boolean confirmResetKeys(final net.minecraft.client.gui.screens.Screen screen) {
      if (!on(OneClient.confirmResetKeys)) return false;
      final Minecraft mc = Minecraft.getInstance();
      mc.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(yes -> {
         if (yes) {
            for (net.minecraft.client.KeyMapping key : mc.options.keyMappings) key.setKey(key.getDefaultKey());
            net.minecraft.client.KeyMapping.resetMapping();
            mc.options.save();
         }
         mc.gui.setScreen(screen);
      }, Component.literal("Reset all key binds?"), Component.literal("Every key bind will go back to its default.")));
      return true;
   }

   public static void effectOverlay(final GuiGraphicsExtractor g, final net.minecraft.world.effect.MobEffectInstance e, final int x, final int y) {
      try { if (on(OneClient.effectTimer)) OneClient.effectTimer.render(g, e, x, y); } catch (Throwable t) { fail("effecttimer", t); }
   }

   public static float fovModifier(final float v) { return on(OneClient.fovChanger) ? OneClient.fovChanger.modifier(v) : v; }

   public static float nightVision(final net.minecraft.world.effect.MobEffectInstance nv, final float a, final float v) {
      return on(OneClient.nightVision) && nv != null ? OneClient.nightVision.scale(nv.getDuration(), a) : v;
   }

   public static int outlineColor(final int v) { return on(OneClient.blockHighlight) ? OneClient.blockHighlight.color() : v; }

   public static float outlineWidth() { return on(OneClient.blockHighlight) ? OneClient.blockHighlight.width.getF() : 1.0F; }

   public static Component nametagText(final Component c) {
      try { return on(OneClient.nickHider) ? OneClient.nickHider.replace(c) : c; } catch (Throwable t) { return c; }
   }

   public static float droppedItemScale() { return on(OneClient.droppedItems) ? OneClient.droppedItems.scale.getF() : 1.0F; }

   public static boolean hideEaglerFps() { return on(OneClient.fpsHud); }
}
