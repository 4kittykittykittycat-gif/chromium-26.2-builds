package net.lunar.client.modules;

import java.util.List;
import java.util.stream.Collectors;
import net.lunar.client.module.Module;
import net.lunar.client.module.ModuleCategory;
import net.lunar.client.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Item slot decorations drawn over inventory and hotbar slots, plus Shulker Preview. */
public final class ItemDecorModules {
	private ItemDecorModules() {
	}

	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

	static String roman(int n) {
		return n >= 0 && n < ROMAN.length ? ROMAN[n] : Integer.toString(n);
	}

	public static void cornerPublic(GuiGraphicsExtractor g, Minecraft mc, String text, int x, int y) {
		corner(g, mc, text, x, y, false, 0xFF55FFFF);
	}

	/** Small text in a slot corner, scaled down like Lunar's decorations. */
	static void corner(GuiGraphicsExtractor g, Minecraft mc, String text, int x, int y, boolean top, int color) {
		g.pose().pushMatrix();
		float s = 0.6f;
		float tx = top ? x + 1 : x + 17 - mc.font.width(text) * s;
		float ty = top ? y + 1 : y + 11;
		g.pose().translate(tx, ty);
		g.pose().scale(s, s);
		g.text(mc.font, text, 0, 0, color, true);
		g.pose().popMatrix();
	}

	/** Lunar's TIERS_AS_STACK_SIZE: material tier letter on tools and armour, level on books. */
	public static final class TiersAsStackSize extends Module {
		public TiersAsStackSize() {
			super("TIERS_AS_STACK_SIZE", "Tiers As Stack Size", "Shows the material tier of tools and armor, and the level of enchanted books, in the slot.", ModuleCategory.QOL, false);
		}

		public void decorate(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
			if (s.isEmpty() || s.getCount() > 1) {
				return;
			}
			ItemEnchantments stored = s.get(DataComponents.STORED_ENCHANTMENTS);
			if (stored != null && stored.size() == 1) {
				for (Holder<Enchantment> e : stored.keySet()) {
					corner(g, mc, roman(stored.getLevel(e)), x, y, false, 0xFFFFFF55);
				}
				return;
			}
			String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
			String tier = path.startsWith("netherite_") ? "N" : path.startsWith("diamond_") ? "D"
					: path.startsWith("iron_") ? "I" : path.startsWith("golden_") ? "G"
					: path.startsWith("stone_") ? "S" : path.startsWith("wooden_") ? "W"
					: path.startsWith("chainmail_") ? "C" : path.startsWith("leather_") ? "L"
					: path.startsWith("copper_") ? "Cu" : null;
			if (tier != null && s.isDamageableItem()) {
				corner(g, mc, tier, x, y, false, 0xFFFFFFFF);
			}
		}
	}

	/** Lunar's POTION_QUICK_DISPLAY: potion effect and strength on the potion's slot. */
	public static final class PotionQuickDisplay extends Module {
		public PotionQuickDisplay() {
			super("POTION_QUICK_DISPLAY", "Potion Quick Display", "Shows the effect and strength of potions right on the item.", ModuleCategory.QOL, false);
		}

		public void decorate(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
			PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
			if (pc == null) {
				return;
			}
			for (MobEffectInstance e : pc.getAllEffects()) {
				String name = e.getEffect().value().getDisplayName().getString();
				String abbr = name.length() > 3 ? name.substring(0, 3) : name;
				corner(g, mc, abbr + (e.getAmplifier() > 0 ? roman(e.getAmplifier() + 1) : ""), x, y, true,
						0xFF000000 | e.getEffect().value().getColor());
				return;
			}
		}
	}

	/** Lunar's ENCHANTMENT_SPRITE_TEXT_DECORATION: the main enchantment on enchanted gear. */
	public static final class EnchantDecoration extends Module {
		public EnchantDecoration() {
			super("ENCHANTMENT_SPRITE_TEXT_DECORATION", "Enchantment Text", "Shows the top enchantment of enchanted gear on its slot.", ModuleCategory.QOL, false);
		}

		public void decorate(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
			if (!s.isEnchanted()) {
				return;
			}
			ItemEnchantments ench = s.getEnchantments();
			Holder<Enchantment> best = null;
			int bestLevel = 0;
			for (Holder<Enchantment> e : ench.keySet()) {
				int lvl = ench.getLevel(e);
				if (lvl > bestLevel) {
					best = e;
					bestLevel = lvl;
				}
			}
			if (best == null) {
				return;
			}
			String name = best.value().description().getString();
			String abbr = name.length() > 3 ? name.substring(0, 3) : name;
			corner(g, mc, abbr + roman(bestLevel), x, y, true, 0xFFB0A0FF);
		}
	}

	/** Lunar's SHULKER_PREVIEW: hover a shulker box to see what's inside. */
	public static final class ShulkerPreview extends Module {
		private final BooleanSetting colored = add(new BooleanSetting("colored", "Dark Background", true));

		public ShulkerPreview() {
			super("SHULKER_PREVIEW", "Shulker Preview", "Hover a shulker box in your inventory to see its contents.", ModuleCategory.QOL, false);
		}

		public void render(GuiGraphicsExtractor g, ItemStack s, int mouseX, int mouseY) {
			ItemContainerContents contents = s.get(DataComponents.CONTAINER);
			if (contents == null || !BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("shulker_box")) {
				return;
			}
			List<ItemStack> items = contents.allItemsCopyStream().collect(Collectors.toList());
			if (items.isEmpty()) {
				return;
			}
			int cols = 9;
			int rows = (items.size() + cols - 1) / cols;
			int w = cols * 18 + 6;
			int h = rows * 18 + 6;
			int x = Math.min(mouseX + 12, g.guiWidth() - w - 2);
			int y = Math.max(2, mouseY - h - 6);
			g.nextStratum();
			g.fill(x, y, x + w, y + h, colored.get() ? 0xF0100010 : 0xF0C6C6C6);
			g.outline(x, y, w, h, 0xFF5000FF);
			for (int i = 0; i < items.size(); i++) {
				ItemStack it = items.get(i);
				int sx = x + 3 + (i % cols) * 18 + 1;
				int sy = y + 3 + (i / cols) * 18 + 1;
				if (!it.isEmpty()) {
					g.item(it, sx, sy);
					if (it.getCount() > 1) {
						String c = Integer.toString(it.getCount());
						g.text(mc.font, c, sx + 17 - mc.font.width(c), sy + 9, 0xFFFFFFFF, true);
					}
				}
			}
		}
	}
}
