package net.lunar.client.modules.hud;

import net.lunar.client.module.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Icon + count HUD elements (Totem Counter, Item Counter for arrows). */
public final class ItemCountModules {
	private ItemCountModules() {
	}

	abstract static class ItemCount extends HudModule {
		private final Item item;
		private ItemStack icon;

		ItemCount(String id, String name, String desc, Item item, float x, float y) {
			super(id, name, desc, false, x, y);
			this.item = item;
		}

		private int count() {
			return mc.player == null ? 0 : mc.player.getInventory().countItem(item);
		}

		@Override
		public int width() {
			return 20 + mc.font.width("x" + Math.max(64, count()));
		}

		@Override
		public int height() {
			return 16;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			int c = editing && mc.player == null ? 12 : count();
			if (c == 0 && !editing) {
				return;
			}
			if (icon == null) {
				icon = new ItemStack(item);
			}
			g.item(icon, 0, 0);
			g.text(mc.font, "x" + c, 18, 4, 0xFFFFFFFF, true);
		}
	}

	public static final class Totems extends ItemCount {
		public Totems() {
			super("TOTEM_COUNTER", "Totem Counter", "Shows how many totems you are carrying.", Items.TOTEM_OF_UNDYING, 0.93f, 0.62f);
		}
	}

	public static final class Potions extends ItemCount {
		public Potions() {
			super("POTION_COUNTER", "Potion Counter", "Shows how many splash potions you are carrying.", Items.SPLASH_POTION, 0.93f, 0.52f);
		}
	}

	public static final class Arrows extends ItemCount {
		public Arrows() {
			super("ITEM_COUNTER", "Arrow Counter", "Shows how many arrows you are carrying.", Items.ARROW, 0.93f, 0.57f);
		}
	}
}
