package eagler.oneclient.mods.hud;

import eagler.oneclient.OneClient;
import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** WASD, mouse buttons (with CPS) and space bar. */
public final class KeystrokesHud extends HudModule {
   public final Setting.Bool showMouse;
   public final Setting.Bool showCps;
   public final Setting.Bool showSpace;
   public final Setting.Color pressedColor;
   public final Setting.Color pressedText;
   private static final int K = 22;
   private static final int G = 2;

   public KeystrokesHud() {
      super("hud_keystrokes", "Keystrokes", "Shows the movement keys and mouse buttons you press.", "Keystrokes", true, 0.995, 0.45);
      this.showMouse = this.add(new Setting.Bool("mouse", "Mouse Buttons", "", true));
      this.showCps = this.add(new Setting.Bool("cps", "CPS on Mouse Buttons", "", true));
      this.showSpace = this.add(new Setting.Bool("space", "Space Bar", "", true));
      this.pressedColor = this.add(new Setting.Color("pressed_color", "Pressed Color", "", 0xCCFFFFFF));
      this.pressedText = this.add(new Setting.Color("pressed_text", "Pressed Text Color", "", 0xFF000000));
   }

   private void key(final GuiGraphicsExtractor g, final Minecraft mc, final int x, final int y, final int w, final int h, final String label, final boolean down) {
      this.key(g, mc, x, y, w, h, label, down, (h - 8) / 2);
   }

   private void key(final GuiGraphicsExtractor g, final Minecraft mc, final int x, final int y, final int w, final int h, final String label, final boolean down, final int labelDy) {
      int bg = down ? this.pressedColor.get() : this.bgColor.get();
      float r = (float)this.bgRadius.get();
      if (r <= 0) g.fill(x, y, x + w, y + h, bg);
      else eagler.oneclient.gui.Ui.round(g, x, y, w, h, r, bg);
      int tw = mc.font.width(label);
      int col = down ? this.pressedText.get() : this.textColor.get();
      g.text(mc.font, label, x + (w - tw) / 2, y + labelDy, col, this.shadow.get() && !down);
   }

   private static String name(final KeyMapping m) {
      String s = m.getTranslatedKeyMessage().getString();
      return s.length() > 3 ? s.substring(0, 3) : s;
   }

   @Override
   public int draw(final GuiGraphicsExtractor g, final Minecraft mc, final boolean preview) {
      int w = K * 3 + G * 2;
      int y = 0;
      this.key(g, mc, K + G, y, K, K, name(mc.options.keyUp), mc.options.keyUp.isDown());
      y += K + G;
      this.key(g, mc, 0, y, K, K, name(mc.options.keyLeft), mc.options.keyLeft.isDown());
      this.key(g, mc, K + G, y, K, K, name(mc.options.keyDown), mc.options.keyDown.isDown());
      this.key(g, mc, (K + G) * 2, y, K, K, name(mc.options.keyRight), mc.options.keyRight.isDown());
      y += K + G;
      if (this.showMouse.get()) {
         int half = (w - G) / 2;
         boolean cps = this.showCps.get() && OneClient.cps != null;
         int mh = cps ? 20 : 14;
         int dy = cps ? 3 : 3;
         this.key(g, mc, 0, y, half, mh, "LMB", mc.mouseHandler.isLeftPressed(), dy);
         this.key(g, mc, half + G, y, w - half - G, mh, "RMB", mc.mouseHandler.isRightPressed(), dy);
         if (cps) {
            String lc = OneClient.cps.cps(0) + " CPS";
            String rc = OneClient.cps.cps(1) + " CPS";
            g.pose().pushMatrix();
            g.pose().translate(0.0F, (float)(y + 13));
            g.pose().scale(0.5F, 0.5F);
            int c0 = mc.mouseHandler.isLeftPressed() ? this.pressedText.get() : this.textColor.get();
            int c1 = mc.mouseHandler.isRightPressed() ? this.pressedText.get() : this.textColor.get();
            g.text(mc.font, lc, (half - mc.font.width(lc) / 2) , 0, c0, false);
            g.text(mc.font, rc, (half + G) * 2 + ((w - half - G) - mc.font.width(rc) / 2), 0, c1, false);
            g.pose().popMatrix();
         }
         y += mh + G;
      }
      if (this.showSpace.get()) {
         boolean down = mc.options.keyJump.isDown();
         int sb = down ? this.pressedColor.get() : this.bgColor.get();
         if (this.bgRadius.get() <= 0) g.fill(0, y, w, y + 10, sb);
         else eagler.oneclient.gui.Ui.round(g, 0, y, w, 10, (float)this.bgRadius.get(), sb);
         int bar = w / 3;
         g.fill((w - bar) / 2, y + 4, (w + bar) / 2, y + 5, down ? this.pressedText.get() : this.textColor.get());
         y += 10;
      }
      return size(w, y);
   }
}
