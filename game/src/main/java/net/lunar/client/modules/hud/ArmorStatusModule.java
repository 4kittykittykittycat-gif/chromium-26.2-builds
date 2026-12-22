package net.lunar.client.modules.hud;

import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorStatusModule extends HudModule {
	private static final int ROW = 17;
	private static final EquipmentSlot[] SLOTS = {
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
	};

	private final ModeSetting damageDisplay = add(new ModeSetting("damage", "Damage Display", "Value", "Value", "Percent", "Off"));
	private final BooleanSetting heldItem = add(new BooleanSetting("held", "Show Held Item", true));
	private final BooleanSetting coloredDamage = add(new BooleanSetting("colored", "Colored Damage", true));

	public ArmorStatusModule() {
		super("ARMORSTATUS", "Armor Status", "Displays your armor and held item durability.", true, 0.93f, 0.70f);
	}

	private ItemStack stack(int i, boolean editing) {
		if (mc.player == null) {
			if (!editing) {
				return ItemStack.EMPTY;
			}
			switch (i) {
				case 0:
					return new ItemStack(Items.DIAMOND_HELMET);
				case 1:
					return new ItemStack(Items.DIAMOND_CHESTPLATE);
				case 2:
					return new ItemStack(Items.DIAMOND_LEGGINGS);
				case 3:
					return new ItemStack(Items.DIAMOND_BOOTS);
				default:
					return new ItemStack(Items.DIAMOND_SWORD);
			}
		}
		return mc.player.getItemBySlot(SLOTS[i]);
	}

	private int rows() {
		return heldItem.get() ? 5 : 4;
	}

	@Override
	public int width() {
		return damageDisplay.is("Off") ? 18 : 52;
	}

	@Override
	public int height() {
		return rows() * ROW;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		for (int i = 0; i < rows(); i++) {
			ItemStack s = stack(i, editing);
			if (s.isEmpty()) {
				continue;
			}
			int y = i * ROW;
			g.item(s, 0, y);
			if (damageDisplay.is("Off") || !s.isDamageableItem()) {
				if (s.getCount() > 1) {
					g.text(mc.font, Integer.toString(s.getCount()), 20, y + 4, 0xFFFFFFFF, true);
				}
				continue;
			}
			int max = s.getMaxDamage();
			int left = max - s.getDamageValue();
			float frac = max <= 0 ? 1f : (float) left / max;
			String t = damageDisplay.is("Percent") ? Math.round(frac * 100f) + "%" : Integer.toString(left);
			g.text(mc.font, t, 20, y + 4, coloredDamage.get() ? durabilityColor(frac) : 0xFFFFFFFF, true);
		}
	}

	private static int durabilityColor(float frac) {
		if (frac > 0.6f) {
			return 0xFF55FF55;
		}
		if (frac > 0.3f) {
			return 0xFFFFFF55;
		}
		if (frac > 0.15f) {
			return 0xFFFFAA00;
		}
		return 0xFFFF5555;
	}
}
