package gg.dawn.eagler.screen;

import gg.dawn.eagler.DawnClient;
import gg.dawn.eagler.HudModule;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Dawn's HUD editor: drag elements to move, scroll to resize, right-click for settings. */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private final Screen parent;
	private HudModule dragging;
	private int grabX;
	private int grabY;
	private boolean snapX;
	private boolean snapY;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("Dawn HUD Editor"));
		this.parent = parent;
	}

	private HudModule at(double mx, double my) {
		List<HudModule> mods = DawnClient.hudModules();
		for (int i = mods.size() - 1; i >= 0; i--) {
			HudModule m = mods.get(i);
			if (!m.isEnabled()) {
				continue;
			}
			int x = m.screenX(this.width);
			int y = m.screenY(this.height);
			int w = Math.round(m.width() * m.scale());
			int h = Math.round(m.height() * m.scale());
			if (Ui.inside(mx, my, x - 2, y - 2, w + 4, h + 4)) {
				return m;
			}
		}
		return null;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (this.minecraft.level == null) {
			super.extractBackground(g, mouseX, mouseY, a);
		} else {
			g.fill(0, 0, this.width, this.height, 0x50000000);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		try {
			this.extractDawn(g, mouseX, mouseY, a);
		} catch (RuntimeException e) {
			// Fail closed: leave the Dawn screen rather than crash the game.
			this.minecraft.execute(() -> this.minecraft.gui.setScreen(this.parent));
		}
	}

	private void extractDawn(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (this.dragging != null && this.snapX) {
			g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x80FF8A3D);
		}
		if (this.dragging != null && this.snapY) {
			g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x80FF8A3D);
		}
		HudModule hover = this.dragging != null ? this.dragging : this.at(mouseX, mouseY);
		for (HudModule m : DawnClient.hudModules()) {
			if (!m.isEnabled()) {
				continue;
			}
			int x = m.screenX(this.width);
			int y = m.screenY(this.height);
			int w = Math.round(m.width() * m.scale());
			int h = Math.round(m.height() * m.scale());
			int color = m == hover ? Ui.ACCENT : 0x80FFFFFF;
			g.outline(x - 2, y - 2, w + 4, h + 4, color);
			DawnClient.renderOne(g, m, this.width, this.height, true);
			if (m == hover) {
				g.text(this.font, m.name, x - 2, y - 12 < 0 ? y + h + 4 : y - 12, Ui.ACCENT, true);
			}
		}
		String hint = "Drag to move  -  Scroll to resize  -  Right-click for settings  -  Esc when done";
		g.centeredText(this.font, hint, this.width / 2, this.height - 46, 0xFFDDDDDD);
		boolean doneHover = Ui.inside(mouseX, mouseY, this.width / 2 - 40, this.height - 32, 80, 18);
		Ui.box(g, this.width / 2 - 40, this.height - 32, 80, 18, doneHover ? Ui.ACCENT : Ui.ACCENT_DIM, Ui.ACCENT);
		g.centeredText(this.font, "Done", this.width / 2, this.height - 27, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (Ui.inside(mx, my, this.width / 2 - 40, this.height - 32, 80, 18)) {
			this.onClose();
			return true;
		}
		HudModule m = this.at(mx, my);
		if (m == null) {
			return true;
		}
		if (event.button() == 1) {
			DawnMenuScreen menu = this.parent instanceof DawnMenuScreen d ? d : new DawnMenuScreen(null);
			menu.openModule(m);
			DawnClient.save();
			this.minecraft.gui.setScreen(menu);
			return true;
		}
		this.dragging = m;
		this.grabX = (int)mx - m.screenX(this.width);
		this.grabY = (int)my - m.screenY(this.height);
		return true;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		HudModule m = this.dragging;
		if (m == null) {
			return false;
		}
		int w = Math.round(m.width() * m.scale());
		int h = Math.round(m.height() * m.scale());
		int nx = (int)event.x() - this.grabX;
		int ny = (int)event.y() - this.grabY;
		nx = Math.max(0, Math.min(this.width - w, nx));
		ny = Math.max(0, Math.min(this.height - h, ny));
		if (nx < SNAP) {
			nx = 0;
		}
		if (ny < SNAP) {
			ny = 0;
		}
		if (this.width - (nx + w) < SNAP) {
			nx = this.width - w;
		}
		if (this.height - (ny + h) < SNAP) {
			ny = this.height - h;
		}
		this.snapX = Math.abs(nx + w / 2 - this.width / 2) < SNAP;
		this.snapY = Math.abs(ny + h / 2 - this.height / 2) < SNAP;
		if (this.snapX) {
			nx = this.width / 2 - w / 2;
		}
		if (this.snapY) {
			ny = this.height / 2 - h / 2;
		}
		m.setScreenPos(nx, ny, this.width, this.height);
		return true;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		this.dragging = null;
		this.snapX = false;
		this.snapY = false;
		return true;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		HudModule m = this.at(x, y);
		if (m != null && scrollY != 0.0) {
			m.scale.set(m.scale.get() + (scrollY > 0 ? 0.05 : -0.05));
			DawnClient.markDirty();
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isEscape()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		DawnClient.save();
		this.minecraft.gui.setScreen(this.parent);
	}
}
