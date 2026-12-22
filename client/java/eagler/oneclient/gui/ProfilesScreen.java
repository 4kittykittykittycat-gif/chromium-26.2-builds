package eagler.oneclient.gui;

import eagler.oneclient.OneClient;
import eagler.oneclient.config.OCConfig;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** OneConfig profiles: whole setups you can switch between, copy, rename and delete. */
public final class ProfilesScreen extends OCScreen {
   private static final float ROW = 28;
   private String error = "";

   public ProfilesScreen(final Screen parent) {
      super(parent, Component.literal("Profiles"));
   }

   @Override
   protected int nav() {
      return NAV_PROFILES;
   }

   @Override
   protected String title() {
      return "Profiles";
   }

   private float newX() {
      return this.closeX() - 8 - 78;
   }

   @Override
   protected void renderHeaderExtras(final GuiGraphicsExtractor g, final int mx, final int my) {
      boolean hov = Ui.in(mx, my, this.newX(), this.fy + 10, 78, 16);
      float hv = Anim.hover("pr:new", hov);
      Ui.round(g, this.newX(), this.fy + 10, 78, 16, 5, Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.12F * hv));
      Ui.icon(g, UiAssets.ICON_PLUS, this.newX() + 7, this.fy + 14, 8, Theme.cur().accentText);
      Ui.textMid(g, "New Profile", this.newX() + 19, this.fy + 18, 7.5F, Ui.SEMIBOLD, Theme.cur().accentText);
   }

   @Override
   protected boolean headerClicked(final double mx, final double my) {
      if (Ui.in(mx, my, this.newX(), this.fy + 10, 78, 16)) {
         Ui.click();
         this.popup = new TextPrompt("New profile (copy of " + OCConfig.activeProfile() + ")", "", this.width / 2.0F, this.height / 2.0F, name -> {
            if (OCConfig.create(name, OCConfig.activeProfile())) this.error = "";
            else this.error = "Choose a different name (1-24 characters, not already used).";
         });
         return true;
      }
      return false;
   }

   @Override
   protected void renderContent(final GuiGraphicsExtractor g, final int mx, final int my, final float a) {
      Theme t = Theme.cur();
      float x = this.cx(), y = this.cy(), w = this.cw();
      Ui.text(g, "Each profile is a full set of OneClient settings. Switching applies it right away.", x, y - 2, 7, Ui.REGULAR, t.text2);
      y += 14;
      List<String> list = OCConfig.profiles();
      String active = OCConfig.activeProfile();
      for (String p : list) {
         boolean act = p.equals(active);
         boolean hov = Ui.in(mx, my, x, y, w, ROW - 4);
         float hv = Anim.hover("pr:" + p, hov);
         Ui.round(g, x, y, w, ROW - 4, 6, t.chip);
         if (hv > 0) Ui.round(g, x, y, w, ROW - 4, 6, Theme.hover(hv));
         if (act) Ui.border(g, x, y, w, ROW - 4, 6, Theme.accent());
         Ui.icon(g, UiAssets.ICON_USERS, x + 8, y + 7, 10, act ? Theme.accent() : t.text2);
         Ui.textMid(g, p, x + 24, y + 12, 8, Ui.SEMIBOLD, t.text);
         if (act) {
            float bw = Ui.width("Active", 6.5F, Ui.SEMIBOLD) + 8;
            float bx = x + 28 + Ui.width(p, 8, Ui.SEMIBOLD);
            Ui.round(g, bx, y + 6, bw, 12, 6, Theme.withAlpha(Theme.accent(), 0.2F));
            Ui.textMid(g, "Active", bx + 4, y + 12, 6.5F, Ui.SEMIBOLD, Theme.accent());
         }
         float ax = x + w - 8;
         int[] icons = {UiAssets.ICON_TRASH, UiAssets.ICON_EDIT, UiAssets.ICON_COPY, UiAssets.ICON_CHECK};
         for (int i = 0; i < icons.length; i++) {
            ax -= 16;
            boolean disabled = (i == 0 || i == 1) && OCConfig.DEFAULT_PROFILE.equals(p) || i == 3 && act;
            if (disabled) continue;
            boolean ih = Ui.in(mx, my, ax, y + 4, 16, 16);
            if (ih) Ui.round(g, ax, y + 4, 16, 16, 4, Theme.hover(1));
            Ui.icon(g, icons[i], ax + 4, y + 8, 8, ih ? (i == 0 ? 0xFFE5484D : t.text) : t.text2);
         }
         y += ROW;
      }
      if (!this.error.isEmpty()) Ui.text(g, this.error, x, y + 2, 7, Ui.REGULAR, 0xFFE5484D);
   }

   @Override
   protected boolean contentClicked(final double mx, final double my, final int button) {
      float x = this.cx(), y = this.cy() + 14, w = this.cw();
      String active = OCConfig.activeProfile();
      for (final String p : OCConfig.profiles()) {
         if (Ui.in(mx, my, x, y, w, ROW - 4)) {
            float ax = x + w - 8;
            for (int i = 0; i < 4; i++) {
               ax -= 16;
               if (!Ui.in(mx, my, ax, y + 4, 16, 16)) continue;
               boolean isDefault = OCConfig.DEFAULT_PROFILE.equals(p);
               Ui.click();
               if (i == 0 && !isDefault) {
                  OCConfig.delete(p);
                  OneClient.reloadAll();
               } else if (i == 1 && !isDefault) {
                  this.popup = new TextPrompt("Rename " + p, p, this.width / 2.0F, this.height / 2.0F, name -> {
                     if (!OCConfig.rename(p, name)) this.error = "Choose a different name (1-24 characters, not already used).";
                     else this.error = "";
                  });
               } else if (i == 2) {
                  this.popup = new TextPrompt("Copy " + p + " as", p + " copy", this.width / 2.0F, this.height / 2.0F, name -> {
                     if (!OCConfig.create(name, p)) this.error = "Choose a different name (1-24 characters, not already used).";
                     else this.error = "";
                  });
               } else if (i == 3 && !p.equals(active)) {
                  OneClient.switchProfile(p);
               }
               return true;
            }
            if (!p.equals(active)) {
               Ui.click();
               OneClient.switchProfile(p);
            }
            return true;
         }
         y += ROW;
      }
      return false;
   }
}
