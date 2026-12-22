package net.lunar.client.gui;

import net.lunar.client.Lunar;
import net.lunar.client.module.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Drag HUD elements around. Scroll over an element to resize it, right click to hide it.
 * Elements snap to the screen centre lines and edges.
 */
public final class LunarHudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private static final int ACCENT = LunarTheme.ACCENT;

	private final @Nullable Screen parent;
	private HudModule dragging;
	private double grabX;
	private double grabY;
	private boolean snappedX;
	private boolean snappedY;
	private int doneX = -1000;
	private int doneY = -1000;

	public LunarHudEditorScreen(@Nullable Screen parent) {
		super(Component.literal("Lunar HUD Editor"));
		this.parent = parent;
	}

	private int w(HudModule m) {
		return Math.round(m.width() * m.scaleFactor());
	}

	private int h(HudModule m) {
		return Math.round(m.height() * m.scaleFactor());
	}

	private @Nullable HudModule at(double mx, double my) {
		var list = Lunar.modules().hud();
		for (int i = list.size() - 1; i >= 0; i--) {
			HudModule m = list.get(i);
			if (!m.isEnabled()) {
				continue;
			}
			int x = m.screenX(this.width);
			int y = m.screenY(this.height);
			if (mx >= x && mx < x + w(m) && my >= y && my < y + h(m)) {
				return m;
			}
		}
		return null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dragging != null) {
			if (snappedX) {
				g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x803E8BFF);
			}
			if (snappedY) {
				g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x803E8BFF);
			}
		}
		HudModule hover = dragging != null ? dragging : at(mouseX, mouseY);
		for (HudModule m : Lunar.modules().hud()) {
			if (!m.isEnabled()) {
				continue;
			}
			int x = m.screenX(this.width);
			int y = m.screenY(this.height);
			if (m == hover) {
				LunarTheme.roundRect(g, x - 2, y - 2, w(m) + 4, h(m) + 4, 3, 0x303E8BFF);
			}
			m.renderAt(g, a, true);
			g.outline(x - 1, y - 1, w(m) + 2, h(m) + 2, m == hover ? ACCENT : 0x40FFFFFF);
		}
		String hint = "Drag to move   |   Scroll to resize   |   Right-click to hide";
		int hw = LunarTheme.width(this.font, hint) + 24 + 64;
		int hx = (this.width - hw) / 2;
		int hy = this.height - 30;
		LunarTheme.roundRect(g, hx, hy, hw, 22, 6, LunarTheme.PANEL);
		LunarTheme.text(g, this.font, hint, hx + 12, LunarTheme.textY(hy, 22), LunarTheme.TEXT_DIM);
		boolean doneHover = LunarTheme.inside(mouseX, mouseY, hx + hw - 60, hy + 3, 56, 16);
		LunarTheme.roundRect(g, hx + hw - 60, hy + 3, 56, 16, 5, doneHover ? LunarTheme.ENABLED_HOVER : LunarTheme.ENABLED);
		LunarTheme.centered(g, this.font, "DONE", hx + hw - 32, LunarTheme.textY(hy + 3, 16), LunarTheme.TEXT);
		doneX = hx + hw - 60;
		doneY = hy + 3;
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (LunarTheme.inside(event.x(), event.y(), doneX, doneY, 56, 16)) {
			this.onClose();
			return true;
		}
		HudModule m = at(event.x(), event.y());
		if (m == null) {
			return super.mouseClicked(event, doubleClick);
		}
		if (event.button() == 1) {
			m.setEnabled(false);
			Lunar.config().markDirty();
			return true;
		}
		if (event.button() == 0) {
			dragging = m;
			grabX = event.x() - m.screenX(this.width);
			grabY = event.y() - m.screenY(this.height);
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) {
			return super.mouseDragged(event, dx, dy);
		}
		int mw = w(dragging);
		int mh = h(dragging);
		int x = (int) Math.round(event.x() - grabX);
		int y = (int) Math.round(event.y() - grabY);

		snappedX = Math.abs(x + mw / 2 - this.width / 2) <= SNAP;
		if (snappedX) {
			x = this.width / 2 - mw / 2;
		} else if (Math.abs(x) <= SNAP) {
			x = 0;
		} else if (Math.abs(x + mw - this.width) <= SNAP) {
			x = this.width - mw;
		}
		snappedY = Math.abs(y + mh / 2 - this.height / 2) <= SNAP;
		if (snappedY) {
			y = this.height / 2 - mh / 2;
		} else if (Math.abs(y) <= SNAP) {
			y = 0;
		} else if (Math.abs(y + mh - this.height) <= SNAP) {
			y = this.height - mh;
		}

		x = Math.max(0, Math.min(x, this.width - mw));
		y = Math.max(0, Math.min(y, this.height - mh));
		dragging.setScreenPos(x, y, this.width, this.height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			snappedX = snappedY = false;
			Lunar.config().markDirty();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		HudModule m = at(x, y);
		if (m == null || scrollY == 0) {
			return super.mouseScrolled(x, y, scrollX, scrollY);
		}
		var settingList = m.settings();
		for (var s : settingList) {
			if (s.id().equals("scale")) {
				s.cycle(scrollY < 0);
				Lunar.config().markDirty();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Lunar.config().saveNow();
		this.minecraft.gui.setScreen(parent);
	}
}
