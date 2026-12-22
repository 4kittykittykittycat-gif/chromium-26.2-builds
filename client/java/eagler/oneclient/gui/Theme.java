package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import net.minecraft.resources.Identifier;

/** OneConfig's themes (Polyfrosted, Catppuccin, Nord), with the same palette slots. */
public final class Theme {
   public final String name;
   public final int page;
   public final int sidebar;
   public final int chip;
   public final int card;
   public final int component;
   public final int popup;
   public final int border;
   public final int text;
   public final int text2;
   public final int accentText;
   public final int accent;
   public final boolean light;
   public final Identifier thumb;

   private Theme(final String name, final String thumb, final boolean light, final int page, final int sidebar, final int chip, final int card, final int component, final int popup, final int border, final int text, final int text2, final int accentText, final int accent) {
      this.name = name;
      this.thumb = Identifier.withDefaultNamespace("textures/oneclient/theme_" + thumb + ".png");
      this.light = light;
      this.page = page;
      this.sidebar = sidebar;
      this.chip = chip;
      this.card = card;
      this.component = component;
      this.popup = popup;
      this.border = border;
      this.text = text;
      this.text2 = text2;
      this.accentText = accentText;
      this.accent = accent;
   }

   public static final Theme[] ALL = {
      new Theme("Polyfrosted Dark", "polyfrosted_dark", false, 0xF211171C, 0xB3151C22, 0x59232D32, 0x59232D32, 0xFF232D32, 0xFF151C22, 0x1AFFFFFF, 0xFFD5DBFF, 0xFF78818D, 0xFFFFFFFF, 0xFF405DFF),
      new Theme("Polyfrosted Light", "polyfrosted_light", true, 0xE6D0D7F3, 0xB3D0D7F3, 0x59EBF2FF, 0x59EBF2FF, 0xFFEBF2FF, 0xFFE3E9FA, 0x33FFFFFF, 0xFF020307, 0xFF757883, 0xFFFFFFFF, 0xFF405DFF),
      new Theme("Catppuccin Latte", "catppuccin_latte", true, 0xB0EFF1F5, 0xB2E6E9EF, 0x80CCD0DA, 0x80DCE0E8, 0xFFDCE0E8, 0xFFE6E9EF, 0x99BCC0CC, 0xFF4C4F69, 0xFF6C6F85, 0xFFEFF1F5, 0xFF8839EF),
      new Theme("Catppuccin Frappe", "catppuccin_frappe", false, 0xC4303446, 0xB3292C3C, 0xB2414559, 0x59414559, 0xFF414559, 0xFF292C3C, 0x8051576D, 0xFFC6D0F5, 0xFF838BA7, 0xFF232634, 0xFFCA9EE6),
      new Theme("Catppuccin Macchiato", "catppuccin_macchiato", false, 0xC424273A, 0xB31E2030, 0xB2363A4F, 0x59363A4F, 0xFF363A4F, 0xFF1E2030, 0x80494D64, 0xFFCAD3F5, 0xFF8087A2, 0xFF181926, 0xFFC6A0F6),
      new Theme("Catppuccin Mocha", "catppuccin_mocha", false, 0xC41E1E2E, 0xB3181825, 0xB2313244, 0x59313244, 0xFF313244, 0xFF181825, 0x8045475A, 0xFFCDD6F4, 0xFF7F849C, 0xFF11111B, 0xFFCBA6F7),
      new Theme("Nord Dark", "nord", false, 0xC42E3440, 0xB33B4252, 0xB2434C5E, 0x59434C5E, 0xFF434C5E, 0xFF3B4252, 0x804C566A, 0xFFECEFF4, 0x99D8DEE9, 0xFF2E3440, 0xFF5E81AC),
      new Theme("Nord Light", "nord_light", true, 0xB0ECEFF4, 0xB2E5E9F0, 0x80D8DEE9, 0x80E5E9F0, 0xFFD8DEE9, 0xFFE5E9F0, 0x99D8DEE9, 0xFF2E3440, 0xFF4C566A, 0xFFECEFF4, 0xFF5E81AC),
   };

   public static String[] names() {
      String[] n = new String[ALL.length];
      for (int i = 0; i < n.length; i++) n[i] = ALL[i].name;
      return n;
   }

   public static Theme cur() {
      OneClient.init();
      int i = OneClient.core == null ? 0 : OneClient.core.theme.get();
      return ALL[Math.max(0, Math.min(ALL.length - 1, i))];
   }

   /** The accent colour: the theme's own, or the user's custom accent. */
   public static int accent() {
      if (OneClient.core != null && OneClient.core.customAccent.get()) return OneClient.core.accentColor.get() | 0xFF000000;
      return cur().accent;
   }

   public static int withAlpha(final int argb, final float a) {
      int alpha = Math.round((argb >>> 24) * Math.max(0, Math.min(1, a)));
      return alpha << 24 | argb & 0xFFFFFF;
   }

   public static int mix(final int a, final int b, final float t) {
      float u = Math.max(0, Math.min(1, t));
      int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
      int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
      return Math.round(aa + (ba - aa) * u) << 24 | Math.round(ar + (br - ar) * u) << 16 | Math.round(ag + (bg - ag) * u) << 8 | Math.round(ab + (bb - ab) * u);
   }

   /** A hover/press overlay that works on both light and dark themes. */
   public static int hover(final float t) {
      return withAlpha(cur().light ? 0x14000000 : 0x14FFFFFF, t);
   }
}
