package net.lunar.client.modules.hud;

import java.util.ArrayList;
import java.util.List;
import net.lunar.client.module.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lunar's COOLDOWNS: item cooldowns (ender pearls, chorus fruit, shields...) with a bar. */
public final class CooldownsModule extends HudModule {
	private static final int ROW = 18;

	public CooldownsModule() {
		super("COOLDOWNS", "Cooldowns", "Shows items that are on cooldown and how long is left.", false, 0.60f, 0.85f);
	}

	private List<ItemStack> onCooldown(boolean editing) {
		List<ItemStack> out = new ArrayList<>();
		if (mc.player != null) {
			ItemCooldowns cd = mc.player.getCooldowns();
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < 9; i++) {
				ItemStack s = inv.getItem(i);
				if (!s.isEmpty() && cd.isOnCooldown(s) && !containsSame(out, s)) {
					out.add(s);
				}
			}
			ItemStack off = mc.player.getOffhandItem();
			if (!off.isEmpty() && cd.isOnCooldown(off) && !containsSame(out, off)) {
				out.add(off);
			}
		}
		if (out.isEmpty() && editing) {
			out.add(new ItemStack(Items.ENDER_PEARL));
		}
		return out;
	}

	private static boolean containsSame(List<ItemStack> list, ItemStack s) {
		for (ItemStack o : list) {
			if (o.getItem() == s.getItem()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public int width() {
		return 70;
	}

	@Override
	public int height() {
		return Math.max(1, onCooldown(true).size()) * ROW;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		List<ItemStack> list = onCooldown(editing);
		int y = 0;
		for (ItemStack s : list) {
			float pct = mc.player == null ? 0.6f : mc.player.getCooldowns().getCooldownPercent(s, partialTicks);
			g.item(s, 0, y);
			int bw = 48;
			g.fill(20, y + 7, 20 + bw, y + 10, 0x80000000);
			g.fill(20, y + 7, 20 + Math.round(bw * pct), y + 10, 0xFFF7A35C);
			y += ROW;
		}
	}
}
