package net.lunar.client.modules.hud;

import java.util.ArrayList;
import java.util.List;
import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.json.JSONArray;
import org.json.JSONObject;

/** Minimap, Waypoints and Markers. Waypoints and markers also show on the minimap. */
public final class MapModules {
	private MapModules() {
	}

	public record Point(String name, int x, int y, int z, int color, long expiresAt) {
	}

	/** Shared store: waypoints persist, markers expire. */
	public static final List<Point> WAYPOINTS = new ArrayList<>();
	public static final List<Point> MARKERS = new ArrayList<>();
	private static final int[] COLORS = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFFFFF55, 0xFFFF55FF, 0xFF55FFFF};

	static String arrow(float playerYaw, double dx, double dz) {
		double target = Math.toDegrees(Math.atan2(-dx, dz));
		double rel = ((target - playerYaw) % 360 + 540) % 360 - 180;
		String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
		int idx = (int) Math.floor(((rel + 360 + 22.5) % 360) / 45.0);
		return arrows[idx % 8];
	}

	/** Lunar's MINIMAP: a top-down map of the area around you. */
	public static final class Minimap extends HudModule {
		private static final int CELLS = 48;
		private final NumberSetting zoom = add(new NumberSetting("zoom", "Blocks Per Pixel", 1, 1, 4, 1));
		private final BooleanSetting showPoints = add(new BooleanSetting("points", "Show Waypoints And Markers", true));
		private final int[] colors = new int[CELLS * CELLS];
		private int refresh;

		public Minimap() {
			super("MINIMAP", "Minimap", "A top-down map of the area around you.", false, 0.86f, 0.02f);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || ++refresh % 10 != 0) {
				return;
			}
			int step = zoom.getInt();
			int px = mc.player.getBlockX();
			int pz = mc.player.getBlockZ();
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int i = 0; i < CELLS; i++) {
				for (int j = 0; j < CELLS; j++) {
					int x = px + (i - CELLS / 2) * step;
					int z = pz + (j - CELLS / 2) * step;
					if (!mc.level.hasChunkAt(x, z)) {
						colors[j * CELLS + i] = 0xFF202020;
						continue;
					}
					int y = mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
					pos.set(x, y, z);
					MapColor mapColor = mc.level.getBlockState(pos).getMapColor(mc.level, pos);
					int col = mapColor == null ? 0 : mapColor.col;
					colors[j * CELLS + i] = col == 0 ? 0xFF303030 : 0xFF000000 | col;
				}
			}
		}

		@Override
		public int width() {
			return CELLS * 2 + 4;
		}

		@Override
		public int height() {
			return CELLS * 2 + 4;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			g.fill(0, 0, width(), height(), 0xFF000000);
			for (int j = 0; j < CELLS; j++) {
				for (int i = 0; i < CELLS; i++) {
					int c = editing && mc.player == null ? ((i + j) % 7 == 0 ? 0xFF4C7A3A : 0xFF5E8F45) : colors[j * CELLS + i];
					g.fill(2 + i * 2, 2 + j * 2, 4 + i * 2, 4 + j * 2, c);
				}
			}
			if (mc.player != null && showPoints.get()) {
				int step = zoom.getInt();
				drawPoints(g, WAYPOINTS, step);
				drawPoints(g, MARKERS, step);
			}
			int c = 2 + CELLS;
			g.fill(c - 1, c - 1, c + 2, c + 2, 0xFFFFFFFF);
			g.outline(0, 0, width(), height(), 0xFF555555);
			g.text(mc.font, "N", c - 2, 3, 0xFFFF5555, true);
		}

		private void drawPoints(GuiGraphicsExtractor g, List<Point> pts, int step) {
			for (Point p : pts) {
				int dx = (p.x() - mc.player.getBlockX()) / step;
				int dz = (p.z() - mc.player.getBlockZ()) / step;
				if (Math.abs(dx) >= CELLS / 2 || Math.abs(dz) >= CELLS / 2) {
					continue;
				}
				int x = 2 + (dx + CELLS / 2) * 2;
				int y = 2 + (dz + CELLS / 2) * 2;
				g.fill(x - 1, y - 1, x + 3, y + 3, p.color());
			}
		}
	}

	/** Lunar's WAYPOINTS: save places and see their distance and direction. */
	public static final class Waypoints extends HudModule {
		private final NumberSetting shown = add(new NumberSetting("shown", "Waypoints Shown", 5, 1, 10, 1));

		public Waypoints() {
			super("WAYPOINTS", "Waypoints", "Press the Add Waypoint key to save where you stand; nearby waypoints are listed with distance and direction. Remove one by adding it again on the same spot.", false, 0.005f, 0.12f);
		}

		@Override
		public void onTick() {
			while (Lunar.keys().addWaypoint.consumeClick()) {
				if (mc.player == null) {
					continue;
				}
				int x = mc.player.getBlockX();
				int y = mc.player.getBlockY();
				int z = mc.player.getBlockZ();
				boolean removed = WAYPOINTS.removeIf(p -> Math.abs(p.x() - x) <= 1 && Math.abs(p.z() - z) <= 1 && Math.abs(p.y() - y) <= 2);
				if (!removed) {
					int n = WAYPOINTS.size() + 1;
					WAYPOINTS.add(new Point("Waypoint " + n, x, y, z, COLORS[(n - 1) % COLORS.length], Long.MAX_VALUE));
				}
				Lunar.config().markDirty();
			}
		}

		private List<String[]> lines(boolean editing) {
			List<String[]> out = new ArrayList<>();
			if (mc.player != null) {
				List<Point> sorted = new ArrayList<>(WAYPOINTS);
				sorted.sort((a, b) -> Double.compare(dist(a), dist(b)));
				for (int i = 0; i < sorted.size() && i < shown.getInt(); i++) {
					Point p = sorted.get(i);
					String dir = arrow(mc.player.getYRot(), p.x() + 0.5 - mc.player.getX(), p.z() + 0.5 - mc.player.getZ());
					out.add(new String[]{p.name(), dir + " " + Math.round(dist(p)) + "m", Integer.toString(p.color())});
				}
			}
			if (out.isEmpty() && editing) {
				out.add(new String[]{"Base", "↗ 120m", Integer.toString(COLORS[0])});
			}
			return out;
		}

		private double dist(Point p) {
			double dx = p.x() + 0.5 - mc.player.getX();
			double dy = p.y() - mc.player.getY();
			double dz = p.z() + 0.5 - mc.player.getZ();
			return Math.sqrt(dx * dx + dy * dy + dz * dz);
		}

		@Override
		public int width() {
			int w = 80;
			for (String[] l : lines(true)) {
				w = Math.max(w, mc.font.width(l[0] + "  " + l[1]) + 8);
			}
			return w;
		}

		@Override
		public int height() {
			return Math.max(1, lines(true).size()) * 10 + 4;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			List<String[]> ls = lines(editing);
			if (ls.isEmpty()) {
				return;
			}
			g.fill(0, 0, width(), ls.size() * 10 + 4, 0x6F000000);
			int y = 3;
			for (String[] l : ls) {
				g.text(mc.font, l[0], 4, y, Integer.parseInt(l[2]), true);
				g.text(mc.font, l[1], width() - 4 - mc.font.width(l[1]), y, 0xFFFFFFFF, true);
				y += 10;
			}
		}

		@Override
		public JSONObject save() {
			JSONObject o = super.save();
			JSONArray arr = new JSONArray();
			for (Point p : WAYPOINTS) {
				JSONObject w = new JSONObject();
				w.put("name", p.name());
				w.put("x", p.x());
				w.put("y", p.y());
				w.put("z", p.z());
				w.put("color", p.color());
				arr.put(w);
			}
			o.put("points", arr);
			return o;
		}

		@Override
		public void load(JSONObject in) {
			WAYPOINTS.clear();
			JSONArray arr = in.optJSONArray("points");
			if (arr != null) {
				for (int i = 0; i < arr.length(); i++) {
					JSONObject w = arr.optJSONObject(i);
					if (w != null) {
						WAYPOINTS.add(new Point(w.optString("name", "Waypoint"), w.optInt("x"), w.optInt("y"), w.optInt("z"), w.optInt("color", COLORS[0]), Long.MAX_VALUE));
					}
				}
			}
			super.load(in);
		}
	}

	/** Lunar's MARKERS: mark the block you're looking at for 60 seconds. */
	public static final class Markers extends HudModule {
		private static final long LIFETIME_MS = 60000L;

		public Markers() {
			super("MARKERS", "Markers", "Press the Place Marker key to mark the block you look at for 60 seconds.", false, 0.42f, 0.40f);
		}

		@Override
		public void onTick() {
			long now = System.currentTimeMillis();
			MARKERS.removeIf(p -> p.expiresAt() < now);
			while (Lunar.keys().placeMarker.consumeClick()) {
				HitResult hit = mc.player == null ? null : mc.player.pick(64.0, 0f, false);
				if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
					BlockPos p = bh.getBlockPos();
					MARKERS.add(new Point("Marker", p.getX(), p.getY(), p.getZ(), 0xFFF7A35C, now + LIFETIME_MS));
					while (MARKERS.size() > 5) {
						MARKERS.remove(0);
					}
				}
			}
		}

		@Override
		public int width() {
			return 90;
		}

		@Override
		public int height() {
			return 5 * 10;
		}

		@Override
		public void render(GuiGraphicsExtractor g, float partialTicks, boolean editing) {
			int y = 0;
			if (mc.player == null) {
				if (editing) {
					g.text(mc.font, "◆ Marker ↑ 24m", 0, 0, 0xFFF7A35C, true);
				}
				return;
			}
			for (Point p : MARKERS) {
				double dx = p.x() + 0.5 - mc.player.getX();
				double dz = p.z() + 0.5 - mc.player.getZ();
				long d = Math.round(Math.sqrt(dx * dx + dz * dz));
				g.text(mc.font, "◆ Marker " + arrow(mc.player.getYRot(), dx, dz) + " " + d + "m", 0, y, p.color(), true);
				y += 10;
			}
		}
	}
}
