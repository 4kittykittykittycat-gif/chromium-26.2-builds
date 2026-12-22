package gg.dawn.eagler.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Dawn's Keybind Search popup: type to filter every keybind and see what it's bound to. */
public class KeybindSearchScreen extends Screen {
	private final Screen parent;
	private EditBox search;
	private final List<KeyMapping> results = new ArrayList<>();
	private double scroll;

	public KeybindSearchScreen(Screen parent) {
		super(Component.literal("Keybind Search"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int w = Math.min(300, this.width - 20);
		this.search = new EditBox(this.font, (this.width - w) / 2, 30, w, 18, Component.literal("Search"));
		this.search.setHint(Component.literal("Search keybinds..."));
		this.search.setResponder(s -> this.refresh());
		this.addRenderableWidget(this.search);
		this.setInitialFocus(this.search);
		this.refresh();
	}

	private void refresh() {
		this.results.clear();
		this.scroll = 0;
		String q = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT).trim();
		for (KeyMapping k : this.minecraft.options.keyMappings) {
			String name = Component.translatable(k.getName()).getString();
			String bound = k.getTranslatedKeyMessage().getString();
			if (q.isEmpty() || name.toLowerCase(Locale.ROOT).contains(q) || bound.toLowerCase(Locale.ROOT).contains(q)) {
				this.results.add(k);
			}
		}
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(0, 0, this.width, this.height, 0xA0000000);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.centeredText(this.font, "Keybind Search", this.width / 2, 14, Ui.ACCENT);
		int w = Math.min(300, this.width - 20);
		int x = (this.width - w) / 2;
		int top = 54;
		int bottom = this.height - 30;
		g.enableScissor(x, top, x + w, bottom);
		int y = top - (int)this.scroll;
		for (KeyMapping k : this.results) {
			if (y + 14 >= top && y <= bottom) {
				g.fill(x, y, x + w, y + 13, 0x60000000);
				String name = Component.translatable(k.getName()).getString();
				String bound = k.isUnbound() ? "Not bound" : k.getTranslatedKeyMessage().getString();
				g.text(this.font, Ui.trim(this.font, name, w - 100), x + 4, y + 3, 0xFFFFFFFF, false);
				g.text(this.font, bound, x + w - 4 - this.font.width(bound), y + 3, k.isUnbound() ? 0xFF888888 : Ui.ACCENT, false);
			}
			y += 15;
		}
		g.disableScissor();
		if (this.results.isEmpty()) {
			g.centeredText(this.font, "No keybinds match", this.width / 2, top + 10, 0xFF999999);
		}
		g.centeredText(this.font, "Click a keybind to open Controls  -  Esc to close", this.width / 2, this.height - 20, 0xFF999999);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		int w = Math.min(300, this.width - 20);
		int x = (this.width - w) / 2;
		if (event.x() >= x && event.x() < x + w && event.y() >= 54 && event.y() < this.height - 30) {
			this.minecraft.gui.setScreen(new KeyBindsScreen(this, this.minecraft.options));
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		double max = Math.max(0, this.results.size() * 15 - (this.height - 84));
		this.scroll = Math.max(0, Math.min(max, this.scroll - scrollY * 15));
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
