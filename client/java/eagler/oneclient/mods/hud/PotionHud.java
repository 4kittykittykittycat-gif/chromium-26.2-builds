package eagler.oneclient.mods.hud;

import eagler.oneclient.config.Setting;
import eagler.oneclient.hud.HudModule;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

/** Active potion effects with names and timers (effecttimerplus / status-effect-bars style). */
public final class PotionHud extends HudModule {
   private static final String[] ROMAN = {"", "", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
   private static PotionHud instance;
   public final Setting.Bool hideVanilla;
   public final Setting.Bool showName;
   private final List<MobEffectInstance> list = new ArrayList<>();

   public PotionHud() {
      super("hud_potions", "Potion Effects", "Active effects with their time left.", "effecttimerplus", true, 0.995, 0.02);
      this.hideVanilla = this.add(new Setting.Bool("hide_vanilla", "Hide Vanilla Icons", "Hide the icons in the top-right corner.", true));
      this.showName = this.add(new Setting.Bool("show_name", "Show Name", "", true));
      this.background.defaultTo(false);
      instance = this;
   }

   public static boolean hidesVanilla() {
      PotionHud p = instance;
      return p != null && p.on() && p.hideVanilla.get();
   }

   @Override
   public boolean shouldRender(final Minecraft mc) {
      return mc.player != null && !mc.player.getActiveEffects().isEmpty();
   }

   @Override
   public int draw(final GuiGraphicsExtractor g, final Minecraft mc, final boolean preview) {
      this.list.clear();
      if (mc.player != null) {
         Collection<MobEffectInstance> effects = mc.player.getActiveEffects();
         for (MobEffectInstance e : effects) if (e.showIcon()) this.list.add(e);
      }
      if (this.list.isEmpty()) {
         String sample = this.showName.get() ? "Speed II  1:30" : "1:30";
         int w = 22 + mc.font.width(sample) + 4;
         if (preview) {
            this.box(g, w, 22);
            g.text(mc.font, sample, 22, 7, this.textColor.get(), this.shadow.get());
         }
         return size(w, 22);
      }
      float tickrate = mc.level != null ? mc.level.tickRateManager().tickrate() : 20.0F;
      int textW = 0;
      String[] lines = new String[this.list.size()];
      for (int i = 0; i < lines.length; i++) {
         MobEffectInstance e = this.list.get(i);
         String time = MobEffectUtil.formatDuration(e, 1.0F, tickrate).getString();
         String name = "";
         if (this.showName.get()) {
            int amp = e.getAmplifier() + 1;
            name = e.getEffect().value().getDisplayName().getString() + (amp < ROMAN.length ? ROMAN[amp] : " " + amp) + "  ";
         }
         lines[i] = name + time;
         textW = Math.max(textW, mc.font.width(lines[i]));
      }
      int w = 22 + textW + 4;
      int h = this.list.size() * 22;
      this.box(g, w, h);
      for (int i = 0; i < lines.length; i++) {
         MobEffectInstance e = this.list.get(i);
         int y = i * 22;
         g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(e.getEffect()), 2, y + 2, 18, 18);
         int col = e.endsWithin(200) && (System.currentTimeMillis() / 400 % 2 == 0) ? 0xFFFF7070 : this.textColor.get();
         g.text(mc.font, lines[i], 22, y + 7, col, this.shadow.get());
      }
      return size(w, h);
   }
}
