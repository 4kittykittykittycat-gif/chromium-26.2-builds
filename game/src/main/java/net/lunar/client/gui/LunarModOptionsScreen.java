package net.lunar.client.gui;

import java.util.List;
import net.lunar.client.Lunar;
import net.lunar.client.module.Module;
import net.lunar.client.setting.BooleanSetting;
import net.lunar.client.setting.ColorSetting;
import net.lunar.client.setting.ModeSetting;
import net.lunar.client.setting.NumberSetting;
import net.lunar.client.setting.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * One mod's options in Lunar's layout: back arrow + mod name in the header, then a row per
 * option with a switch, slider, arrows or colour swatch on the right.
 */
public final class LunarModOptionsScreen extends Screen {
	private static final int ROW_H = 24;
	private static final int HEADER_H = 40;

	private final Screen parent;
	private final Module module;
	private int scroll;
	private final LunarScrollbar bar = new LunarScrollbar();
	private NumberSetting draggingSlider;
	private int sliderX;
	private int sliderW;

	private int px;
	private int py;
	private int pw;
	private int ph;

	public LunarModOptionsScreen(Screen parent, Module module) {
		super(Component.literal(module.name()));
		this.parent = parent;
		this.module = module;
	}

	@Override
	protected void init() {
		pw = Math.min(this.width - 40, 360);
		ph = Math.min(this.height - 30, 300);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
	}

	private int rowsTop() {
		return py + HEADER_H;
	}

	private int rowsBottom() {
		return py + ph - 12;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, this.width, this.height, LunarTheme.BACKDROP);
		LunarTheme.roundRect(g, px - 1, py - 1, pw + 2, ph + 2, 9, LunarTheme.PANEL_BORDER);
		LunarTheme.roundRect(g, px, py, pw, ph, 8, LunarTheme.PANEL);

		boolean backHover = LunarTheme.inside(mouseX, mouseY, px + 10, py + 10, 20, 20);
		LunarTheme.roundRect(g, px + 10, py + 10, 20, 20, 5, backHover ? LunarTheme.CARD_HOVER : LunarTheme.CARD);
		LunarIcons.draw(g, LunarIcons.BACK, px + 13, py + 13, 14, 14);
		Identifier icon = LunarIcons.forModule(module);
		int nameX = px + 38;
		if (icon != null) {
			LunarIcons.draw(g, icon, nameX, py + 10, 20, 20);
			nameX += 26;
		}
		LunarTheme.text(g, this.font, module.name().toUpperCase(), nameX, py + 16, LunarTheme.TEXT);

		// enabled switch in the header, like Lunar
		LunarTheme.toggleSwitch(g, px + pw - 36, py + 14, module.isEnabled());
		g.fill(px + 12, py + HEADER_H - 6, px + pw - 12, py + HEADER_H - 5, 0x20FFFFFF);

		List<Setting> settings = module.settings();
		int content = settings.size() * ROW_H;
		int maxScroll = Math.max(0, content - (rowsBottom() - rowsTop()));
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		bar.layout(px + pw - 8, rowsTop(), rowsBottom(), maxScroll);
		g.enableScissor(px, rowsTop(), px + pw, rowsBottom());
		int y = rowsTop() - scroll;
		for (Setting s : settings) {
			row(g, s, px + 12, y, pw - 24, mouseX, mouseY);
			y += ROW_H;
		}
		g.disableScissor();
		bar.render(g, scroll, mouseX, mouseY);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void row(GuiGraphicsExtractor g, Setting s, int x, int y, int w, int mx, int my) {
		boolean hover = LunarTheme.inside(mx, my, x, y, w, ROW_H - 4);
		LunarTheme.roundRect(g, x, y, w, ROW_H - 4, 4, hover ? LunarTheme.CARD_HOVER : LunarTheme.CARD);
		LunarTheme.text(g, this.font, s.name(), x + 8, y + 6, LunarTheme.TEXT);
		int right = x + w - 8;
		if (s instanceof BooleanSetting b) {
			LunarTheme.toggleSwitch(g, right - 22, y + 4, b.get());
		} else if (s instanceof NumberSetting n) {
			int sw = 110;
			int sx = right - sw - 34;
			double t = (n.get() - n.min()) / Math.max(1e-9, n.max() - n.min());
			LunarTheme.roundRect(g, sx, y + 8, sw, 4, 2, LunarTheme.SWITCH_OFF);
			LunarTheme.roundRect(g, sx, y + 8, (int) Math.round(sw * t), 4, 2, LunarTheme.ACCENT);
			int knob = sx + (int) Math.round(sw * t) - 4;
			LunarTheme.roundRect(g, knob, y + 6, 8, 8, 4, 0xFFFFFFFF);
			String v = n.displayValue();
			LunarTheme.text(g, this.font, v, right - LunarTheme.width(this.font, v), y + 6, LunarTheme.TEXT_DIM);
		} else if (s instanceof ColorSetting c) {
			LunarTheme.roundRect(g, right - 30, y + 3, 30, 14, 3, 0xFF000000 | c.get());
		} else if (s instanceof ModeSetting m) {
			String v = m.displayValue();
			int vw = Math.min(140, LunarTheme.width(this.font, v));
			LunarTheme.text(g, this.font, "<", right - vw - 20, y + 6, LunarTheme.TEXT_DIM);
			LunarTheme.text(g, this.font, v, right - vw - 8, y + 6, LunarTheme.TEXT);
			LunarTheme.text(g, this.font, ">", right - 4, y + 6, LunarTheme.TEXT_DIM);
		} else {
			String v = s.displayValue();
			LunarTheme.text(g, this.font, v, right - LunarTheme.width(this.font, v), y + 6, LunarTheme.TEXT);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (LunarTheme.inside(mx, my, px + 10, py + 10, 20, 20)) {
			this.onClose();
			return true;
		}
		if (LunarTheme.inside(mx, my, px + pw - 36, py + 14, 22, 12)) {
			module.toggle();
			Lunar.config().markDirty();
			return true;
		}
		int barScroll = bar.press(mx, my, scroll);
		if (barScroll >= 0) {
			scroll = barScroll;
			return true;
		}
		if (my < rowsTop() || my >= rowsBottom()) {
			return super.mouseClicked(event, doubleClick);
		}
		int x = px + 12;
		int w = pw - 24;
		int y = rowsTop() - scroll;
		for (Setting s : module.settings()) {
			if (LunarTheme.inside(mx, my, x, y, w, ROW_H - 4)) {
				if (s instanceof net.lunar.client.setting.StringSetting text) {
					this.minecraft.gui.setScreen(new LunarTextInputScreen(this, text));
					return true;
				}
				if (s instanceof NumberSetting n) {
					sliderW = 110;
					sliderX = x + w - 8 - sliderW - 34;
					draggingSlider = n;
					applySlider(mx);
				} else {
					s.cycle(event.button() == 1);
				}
				Lunar.config().markDirty();
				return true;
			}
			y += ROW_H;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void applySlider(double mx) {
		double t = Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
		draggingSlider.set(draggingSlider.min() + t * (draggingSlider.max() - draggingSlider.min()));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingSlider != null) {
			applySlider(event.x());
			return true;
		}
		if (bar.isDragging()) {
			scroll = bar.drag(event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (draggingSlider != null) {
			draggingSlider = null;
			Lunar.config().markDirty();
			return true;
		}
		if (bar.isDragging()) {
			bar.release();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll -= (int) Math.round(scrollY * 20);
		return true;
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
