package eaglercraftonline;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Keeps the main menu and the pause menu to our own buttons. Buttons that built-in mods add (Replays, Social,
 * Performance Mode, ...) aren't lost: they move to Options > Mods and extras.
 */
public final class MenuWidgets {
	private MenuWidgets() {
	}

	private static final List<AbstractButton> titleExtras = new ArrayList<>();
	private static final List<AbstractButton> pauseExtras = new ArrayList<>();
	/** The build's own mods screen, if it has one: given the screen to go back to, returns the mods screen. */
	public static Function<Screen, Screen> modsScreen = p -> { net.lunar.client.Lunar.openModMenu(p); return null; };

	public static void collect(boolean pause, List<AbstractButton> found) {
		List<AbstractButton> l = pause ? pauseExtras : titleExtras;
		l.clear();
		for (AbstractButton b : found) {
			if (b.active && b.getMessage() != null && b.getMessage().getString().trim().length() > 1 && !known(b.getMessage().getString())) l.add(b);
		}
	}

	private static boolean known(String s) {
		return s.equalsIgnoreCase("Mods") || s.equalsIgnoreCase("Relays") || s.toLowerCase().contains("bedrock");
	}

	public static boolean hasExtras(boolean pause) {
		return modsScreen != null || !(pause ? pauseExtras : titleExtras).isEmpty();
	}

	/** Options > Mods and extras */
	public static class ExtrasScreen extends Screen {
		private final Screen parent;
		private final boolean pause;

		public ExtrasScreen(Screen parent, boolean pause) {
			super(Component.literal("Mods and extras"));
			this.parent = parent;
			this.pause = pause;
		}

		@Override
		protected void init() {
			int x = this.width / 2 - 100, y = 40;
			if (modsScreen != null) {
				this.addRenderableWidget(Button.builder(Component.literal("Mods"), b -> {
					Screen s = modsScreen.apply(this);
					if (s != null) this.minecraft.gui.setScreen(s);
				}).bounds(x, y, 200, 20).build());
				y += 24;
			}
			for (AbstractButton b : pause ? pauseExtras : titleExtras) {
				if (y > this.height - 54) break;
				b.setX(x);
				b.setY(y);
				b.setWidth(200);
				this.addRenderableWidget(b);
				y += 24;
			}
			this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, this.height - 28, 200, 20).build());
		}

		@Override
		public void onClose() {
			this.minecraft.gui.setScreen(this.parent);
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
			super.extractRenderState(g, mx, my, a);
			g.centeredText(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
		}
	}
}
