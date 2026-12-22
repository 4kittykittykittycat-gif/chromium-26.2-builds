package net.lunar.client.gui;

import net.lunar.client.Lunar;
import net.lunar.client.setting.StringSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Small Lunar-styled dialog for editing a text option. Enter or Done saves, Esc cancels. */
public final class LunarTextInputScreen extends Screen {
	private final Screen parent;
	private final StringSetting setting;
	private EditBox box;
	private int px;
	private int py;
	private static final int PW = 260;
	private static final int PH = 76;

	public LunarTextInputScreen(Screen parent, StringSetting setting) {
		super(Component.literal(setting.name()));
		this.parent = parent;
		this.setting = setting;
	}

	@Override
	protected void init() {
		px = (this.width - PW) / 2;
		py = (this.height - PH) / 2;
		box = new EditBox(this.font, px + 12, py + 26, PW - 24, 16, Component.literal(setting.name()));
		box.setMaxLength(setting.maxLength());
		box.setValue(setting.get());
		this.addRenderableWidget(box);
		this.setInitialFocus(box);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, this.width, this.height, LunarTheme.BACKDROP);
		LunarTheme.roundRect(g, px - 1, py - 1, PW + 2, PH + 2, 9, LunarTheme.PANEL_BORDER);
		LunarTheme.roundRect(g, px, py, PW, PH, 8, LunarTheme.PANEL);
		LunarTheme.text(g, this.font, setting.name().toUpperCase(), px + 12, py + 10, LunarTheme.TEXT);
		boolean hover = LunarTheme.inside(mouseX, mouseY, px + PW - 72, py + PH - 26, 60, 18);
		LunarTheme.roundRect(g, px + PW - 72, py + PH - 26, 60, 18, 5, hover ? LunarTheme.ENABLED_HOVER : LunarTheme.ENABLED);
		LunarTheme.centered(g, this.font, "DONE", px + PW - 42, py + PH - 21, LunarTheme.TEXT);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void save() {
		setting.set(box.getValue());
		Lunar.config().markDirty();
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (LunarTheme.inside(event.x(), event.y(), px + PW - 72, py + PH - 26, 60, 18)) {
			save();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 257 || event.key() == 335) { // Enter / keypad Enter
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(parent);
	}
}
