package net.lunar.client.modules.hud;

import java.util.ArrayList;
import java.util.List;
import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public final class CoordinatesModule extends HudModule {
	private static final int PAD = 4;

	private final BooleanSetting background = add(backgroundSetting());
	private final BooleanSetting showDirection = add(new BooleanSetting("direction", "Show Direction", true));
	private final BooleanSetting showBiome = add(new BooleanSetting("biome", "Show Biome", false));
	private final BooleanSetting decimals = add(new BooleanSetting("decimals", "Decimals", false));
	private final ColorSetting labelColor = add(new ColorSetting("labelColor", "Label Color", 0xFFF7A35C));
	private final ColorSetting valueColor = add(new ColorSetting("valueColor", "Value Color", 0xFFFFFFFF));

	public CoordinatesModule() {
		super("COORDINATES", "Coordinates", "Displays your coordinates, facing and biome.", true, 0.005f, 0.30f);
	}

	private List<String[]> lines(boolean editing) {
		List<String[]> out = new ArrayList<>(5);
		LocalPlayer p = mc.player;
		if (p == null) {
			out.add(new String[]{"X", "128"});
			out.add(new String[]{"Y", "64"});
			out.add(new String[]{"Z", "-256"});
			if (showDirection.get()) {
				out.add(new String[]{"F", "North (-Z)"});
			}
			if (showBiome.get()) {
				out.add(new String[]{"B", "plains"});
			}
			return out;
		}
		out.add(new String[]{"X", fmt(p.getX())});
		out.add(new String[]{"Y", fmt(p.getY())});
		out.add(new String[]{"Z", fmt(p.getZ())});
		if (showDirection.get()) {
			out.add(new String[]{"F", facing(p.getYRot())});
		}
		if (showBiome.get() && mc.level != null) {
			String biome = mc.level.getBiome(p.blockPosition()).getRegisteredName();
			int colon = biome.indexOf(':');
			out.add(new String[]{"B", colon >= 0 ? biome.substring(colon + 1) : biome});
		}
		return out;
	}

	private String fmt(double v) {
		if (decimals.get()) {
			return Double.toString(Math.round(v * 10.0) / 10.0);
		}
		return Integer.toString((int) Math.floor(v));
	}

	private static String facing(float yaw) {
		float y = yaw % 360.0f;
		if (y < 0) {
			y += 360.0f;
		}
		int idx = (int) Math.floor((y + 45.0f) / 90.0f) & 3;
		switch (idx) {
			case 0:
				return "South (+Z)";
			case 1:
				return "West (-X)";
			case 2:
				return "North (-Z)";
			default:
				return "East (+X)";
		}
	}

	@Override
	public int width() {
		int w = 70;
		for (String[] l : lines(true)) {
			w = Math.max(w, mc.font.width(l[0] + ": " + l[1]) + PAD * 2);
		}
		return w;
	}

	@Override
	public int height() {
		return lines(true).size() * (mc.font.lineHeight + 1) + PAD * 2 - 1;
	}

	@Override
	public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
		List<String[]> ls = lines(editing);
		if (background.get()) {
			g.fill(0, 0, width(), height(), 0x6F000000);
		}
		int y = PAD;
		for (String[] l : ls) {
			String label = l[0] + ": ";
			g.text(mc.font, label, PAD, y, labelColor.get(), true);
			g.text(mc.font, l[1], PAD + mc.font.width(label), y, valueColor.get(), true);
			y += mc.font.lineHeight + 1;
		}
	}
}
