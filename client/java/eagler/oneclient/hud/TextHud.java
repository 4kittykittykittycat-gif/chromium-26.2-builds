package eagler.oneclient.hud;

import eagler.oneclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A single-line text HUD element, EvergreenHUD style: "Title: value" with optional brackets. */
public abstract class TextHud extends HudModule {
   public final Setting.Bool showTitle;
   public final Setting.Bool brackets;
   /** Cached text, refreshed a few times a second; string building is slow in the browser build. */
   private String cached = "";
   private long cachedAt;
   private final long refreshMs;

   protected TextHud(final String id, final String name, final String description, final String origin, final boolean on, final double defX, final double defY, final long refreshMs) {
      super(id, name, description, origin, on, defX, defY);
      this.showTitle = this.add(new Setting.Bool("show_title", "Show Title", "Prefix the value with its name.", true));
      this.brackets = this.add(new Setting.Bool("brackets", "Brackets", "Wrap the text in [ ].", false));
      this.refreshMs = refreshMs;
   }

   /** Title shown before the value, e.g. "FPS". */
   protected abstract String title();

   /** The value text. Only called a few times a second. */
   protected abstract String value(Minecraft mc, boolean preview);

   /** Whether there is anything to show right now (checked every frame, keep it cheap). */
   protected boolean visible(final Minecraft mc) {
      return true;
   }

   @Override
   public boolean shouldRender(final Minecraft mc) {
      return this.visible(mc);
   }

   @Override
   public int draw(final GuiGraphicsExtractor g, final Minecraft mc, final boolean preview) {
      long now = System.currentTimeMillis();
      if (preview || now - this.cachedAt >= this.refreshMs || this.cached.isEmpty()) {
         String v = this.value(mc, preview);
         if (v == null) v = preview ? "--" : "";
         String s = this.showTitle.get() && !this.title().isEmpty() ? this.title() + ": " + v : v;
         if (this.brackets.get()) s = "[" + s + "]";
         this.cached = s;
         this.cachedAt = now;
      }
      Font font = mc.font;
      int pad = this.background.get() ? 4 : 0;
      int w = font.width(this.cached) + pad * 2;
      int h = 9 + pad * 2 - (pad > 0 ? 1 : 0);
      this.box(g, w, h);
      g.text(font, this.cached, pad, pad, this.textColor.get(), this.shadow.get());
      return size(w, h);
   }
}
