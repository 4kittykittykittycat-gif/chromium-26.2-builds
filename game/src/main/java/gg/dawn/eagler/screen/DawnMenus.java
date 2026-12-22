package gg.dawn.eagler.screen;

import gg.dawn.eagler.DawnClient;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * Dawn's native title and pause screens (assets/dawn/ui/menu/title.xml, pause.xml, menu.css), applied to the real
 * vanilla/Eaglercraft screens: their own buttons stay in place (hidden), and Dawn-styled buttons press them, so every
 * Eaglercraft behaviour (worker warm-up, relays, LAN, server dialogs) keeps working. Left out on purpose: account
 * chip, Discord, cloak, launcher notices, streaks, news banners, store, cosmetics, social and the featured server
 * list.
 */
public final class DawnMenus {
	private static Screen styled;
	private static final List<DawnButton> ITEMS = new ArrayList<>();
	private static boolean skipNextPause;

	private DawnMenus() {
	}

	public static boolean enabled() {
		return DawnClient.dawnMenusEnabled();
	}

	public static boolean isStyled(Screen screen) {
		return screen != null && screen == styled;
	}

	private static String key(AbstractWidget w) {
		Component msg = w.getMessage();
		if (msg != null && msg.getContents() instanceof TranslatableContents tc) {
			return tc.getKey();
		}
		return "";
	}

	private static void hide(AbstractWidget w) {
		w.visible = false;
	}

	// ------------------------------------------------------------------ title

	/** Hook: end of {@code TitleScreen.init}. */
	public static void decorateTitle(Screen screen, List<? extends GuiEventListener> children, Consumer<AbstractWidget> add) {
		styled = null;
		ITEMS.clear();
		List<AbstractWidget> hideList = new ArrayList<>();
		List<AbstractWidget> addList = new ArrayList<>();
		try {
			if (buildTitle(screen, children, hideList, addList)) {
				apply(hideList, addList, add);
				styled = screen;
			}
		} catch (RuntimeException e) {
			styled = null;
			ITEMS.clear();
		}
	}

	private static void apply(List<AbstractWidget> hideList, List<AbstractWidget> addList, Consumer<AbstractWidget> add) {
		for (AbstractWidget w : hideList) {
			w.visible = false;
		}
		for (AbstractWidget w : addList) {
			add.accept(w);
		}
	}

	private static boolean buildTitle(Screen screen, List<? extends GuiEventListener> children, List<AbstractWidget> hideList, List<AbstractWidget> addList) {
		if (!enabled()) {
			return false;
		}
		int width = screen.width;
		int height = screen.height;
		float u = DawnUi.unit(width, height);

		AbstractButton single = null;
		AbstractButton multi = null;
		AbstractButton options = null;
		AbstractButton quit = null;
		List<AbstractButton> icons = new ArrayList<>();
		List<AbstractButton> extras = new ArrayList<>();
		for (GuiEventListener l : new ArrayList<>(children)) {
			if (!(l instanceof AbstractWidget w)) {
				continue;
			}
			if (w instanceof PlainTextButton) {
				hideList.add(w);
				continue;
			}
			if (!(w instanceof AbstractButton b)) {
				hideList.add(w);
				continue;
			}
			String k = key(w);
			hideList.add(w);
			if (k.equals("menu.singleplayer")) {
				single = b;
			} else if (k.equals("menu.multiplayer")) {
				multi = b;
			} else if (k.equals("menu.options")) {
				options = b;
			} else if (k.equals("menu.quit") || k.equals("menu.credits")) {
				quit = b;
			} else if (w instanceof SpriteIconButton) {
				icons.add(b);
			} else {
				extras.add(b);
			}
		}

		// Centre column: logo (260 x 94.5, 44 below) then 364x64 links 16 apart.
		List<Object[]> links = new ArrayList<>();
		if (single != null) {
			links.add(new Object[] {single, "singleplayer"});
		}
		if (multi != null) {
			links.add(new Object[] {multi, "multiplayer"});
		}
		for (AbstractButton b : extras) {
			links.add(new Object[] {b, eoIcon(b)});
		}
		if (options != null) {
			links.add(new Object[] {options, "settings"});
		}
		int logoW = DawnUi.px(260, u);
		int logoH = Math.round(logoW * 625.0F / 1720.0F);
		int linkW = DawnUi.px(364, u);
		int linkH = DawnUi.px(64, u);
		int gap = DawnUi.px(16, u);
		int group = logoH + DawnUi.px(44, u) + links.size() * linkH + Math.max(0, links.size() - 1) * gap;
		int quitH = DawnUi.px(64, u);
		int quitY = height - DawnUi.px(92, u) - quitH;
		int top = Math.max(DawnUi.px(24, u), Math.min((height - group) / 2, quitY - group - DawnUi.px(16, u)));
		logoTop = top;
		logoSize = new int[] {logoW, logoH};
		int y = top + logoH + DawnUi.px(44, u);
		for (Object[] link : links) {
			AbstractButton vanilla = (AbstractButton)link[0];
			DawnButton b = new DawnButton(DawnButton.Kind.LINK, (width - linkW) / 2, y, linkW, linkH, u, vanilla.getMessage(), (String)link[1], null, 20, false,
				input -> vanilla.onPress(input));
			b.active = vanilla.active;
			addList.add(b);
			y += linkH + gap;
		}

		if (quit != null) {
			AbstractButton vanilla = quit;
			Font font = Minecraft.getInstance().font;
			float s = DawnUi.textScale(24, u);
			int textW = DawnUi.width(font, DawnUi.label(vanilla.getMessage().getString().toUpperCase(), true), s);
			int quitW = Math.max(DawnUi.px(284, u), textW + DawnUi.px(60, u));
			addList.add(new DawnButton(DawnButton.Kind.PRIMARY, (width - quitW) / 2, quitY, quitW, quitH, u, vanilla.getMessage(), null, null, 24, true,
				input -> vanilla.onPress(input)));
		}

		// Top-right main menu: 64x64 items 12 apart, 80 from the top and 128 from the right.
		List<DawnButton> items = new ArrayList<>();
		items.add(new DawnButton(DawnButton.Kind.ITEM, 0, 0, 1, 1, u, Component.literal("Dawn Mods"), "dawn_mods", null, 16, true,
			input -> Minecraft.getInstance().gui.setScreen(new DawnMenuScreen(screen))));
		for (AbstractButton b : icons) {
			Identifier sprite = spriteFor(key(b));
			Component label = b.getMessage();
			items.add(new DawnButton(DawnButton.Kind.ITEM, 0, 0, 1, 1, u, label, sprite == null ? "settings" : null, sprite, 16, true,
				input -> b.onPress(input)));
		}
		layoutItems(items, width, u, addList::add);
		return true;
	}

	/** Icons for the Eaglercraft Online links. */
	private static String eoIcon(AbstractWidget w) {
		String s = w.getMessage().getString();
		return s.equals("Realms") ? "realms" : s.equals("Edit Profile") ? "edit_mods" : null;
	}

	private static int logoTop;
	private static int[] logoSize = {0, 0};

	private static Identifier spriteFor(String key) {
		if (key.startsWith("options.language")) {
			return Identifier.withDefaultNamespace("icon/language");
		}
		if (key.startsWith("options.accessibility")) {
			return Identifier.withDefaultNamespace("icon/accessibility");
		}
		if (key.startsWith("eagler.menu.profile")) {
			return Identifier.withDefaultNamespace("spectator/teleport_to_player");
		}
		return null;
	}

	private static void layoutItems(List<DawnButton> items, int width, float u, Consumer<AbstractWidget> add) {
		int size = DawnUi.px(64, u);
		int gap = DawnUi.px(12, u);
		int top = DawnUi.px(80, u);
		int right = width - DawnUi.px(128, u);
		int x = right - items.size() * size - (items.size() - 1) * gap;
		x = Math.max(DawnUi.px(16, u), x);
		for (DawnButton b : items) {
			b.setX(x);
			b.setY(top);
			b.setWidth(size);
			b.setHeight(size);
			add.accept(b);
			ITEMS.add(b);
			x += size + gap;
		}
	}

	/** Hook: {@code TitleScreen.extractRenderState}, after the panorama. */
	public static void renderTitleBackdrop(GuiGraphicsExtractor g, int width, int height) {
		try {
			renderTitleBackdropImpl(g, width, height);
		} catch (RuntimeException ignored) {
		}
	}

	private static void renderTitleBackdropImpl(GuiGraphicsExtractor g, int width, int height) {
		// Dark tint over the panorama (FlowScreen) and the homepage overlay fade (#000 -> transparent at 20%).
		g.fill(0, 0, width, height, 0x700D0F12);
		DawnUi.topFade(g, width, height, 0.20F, 0xFF000000);
		float u = DawnUi.unit(width, height);
		DawnUi.image(g, "logo_gold", (width - logoSize[0]) / 2, logoTop, logoSize[0], logoSize[1], 520, 189);
	}

	/** Hook: {@code TitleScreen.extractRenderState}, after the widgets. */
	public static void renderTitleOverlay(GuiGraphicsExtractor g, Font font, int width, int height) {
		try {
			renderTitleOverlayImpl(g, font, width, height);
		} catch (RuntimeException ignored) {
		}
	}

	private static void renderTitleOverlayImpl(GuiGraphicsExtractor g, Font font, int width, int height) {
		float u = DawnUi.unit(width, height);
		float s = DawnUi.textScale(20, u);
		Component version = Component.literal(DawnClient.VERSION + " - not endorsed by DigitalIngot");
		float y = height - DawnUi.px(48, u) - DawnUi.px(24, u);
		Component account = Component.literal(eaglercraftonline.EaglercraftOnlineBuild.versionLine() + "  |  Current Account: "
				+ net.lax1dude.eaglercraft.v1_8.profile.EaglerProfile.getName());
		float accountY = y - DawnUi.px(30, u) - 2;
		DawnUi.textCentered(g, font, account, width / 2.0F, accountY + 1, s, 0x8C000000, false);
		DawnUi.textCentered(g, font, account, width / 2.0F, accountY, s, DawnUi.SECONDARY_NEUTRAL, false);
		DawnUi.textCentered(g, font, version, width / 2.0F, y + 1, s, 0x8C000000, false);
		DawnUi.textCentered(g, font, version, width / 2.0F, y, s, DawnUi.SECONDARY_NEUTRAL, false);
		g.nextStratum();
		for (DawnButton b : ITEMS) {
			b.extractItemTooltip(g);
		}
	}

	// ------------------------------------------------------------------ pause

	/** Hook: end of {@code PauseScreen.init}. */
	public static void decoratePause(PauseScreen screen, List<? extends GuiEventListener> children, Consumer<AbstractWidget> add) {
		styled = null;
		ITEMS.clear();
		List<AbstractWidget> hideList = new ArrayList<>();
		List<AbstractWidget> addList = new ArrayList<>();
		try {
			if (buildPause(screen, children, hideList, addList)) {
				apply(hideList, addList, add);
				styled = screen;
			}
		} catch (RuntimeException e) {
			styled = null;
			ITEMS.clear();
		}
	}

	private static boolean buildPause(PauseScreen screen, List<? extends GuiEventListener> children, List<AbstractWidget> hideList, List<AbstractWidget> addList) {
		if (!enabled() || !screen.showsPauseMenu()) {
			return false;
		}
		if (skipNextPause) {
			skipNextPause = false;
			return false;
		}
		int width = screen.width;
		int height = screen.height;
		float u = DawnUi.unit(width, height);
		List<AbstractButton> buttons = new ArrayList<>();
		for (GuiEventListener l : new ArrayList<>(children)) {
			if (!(l instanceof AbstractWidget w)) {
				continue;
			}
			if (w.getClass().getSimpleName().equals("RelaySettingsLink")) {
				continue; // Eaglercraft relay settings link stays as it is.
			}
			hideList.add(w);
			if (w instanceof AbstractButton b) {
				buttons.add(b);
			}
		}
		int logoW = DawnUi.px(260, u);
		int logoH = Math.round(logoW * 625.0F / 1720.0F);
		int linkW = DawnUi.px(364, u);
		int gap = DawnUi.px(12, u);
		int avail = height - DawnUi.px(48, u) - logoH - DawnUi.px(44, u);
		int linkH = DawnUi.px(64, u);
		while (linkH > 14 && buttons.size() * (linkH + gap) > avail) {
			linkH--;
		}
		int group = logoH + DawnUi.px(44, u) + buttons.size() * linkH + Math.max(0, buttons.size() - 1) * gap;
		int top = Math.max(DawnUi.px(16, u), (height - group) / 2);
		logoTop = top;
		logoSize = new int[] {logoW, logoH};
		int y = top + logoH + DawnUi.px(44, u);
		for (AbstractButton vanilla : buttons) {
			DawnButton b = new DawnButton(DawnButton.Kind.LINK, (width - linkW) / 2, y, linkW, linkH, u, vanilla.getMessage(), eoIcon(vanilla) != null ? eoIcon(vanilla) : pauseIcon(key(vanilla)),
				null, 20, false, input -> {
					if (vanilla.active) {
						vanilla.onPress(input);
					}
				});
			b.active = vanilla.active;
			addList.add(b);
			y += linkH + gap;
		}
		List<DawnButton> items = new ArrayList<>();
		items.add(new DawnButton(DawnButton.Kind.ITEM, 0, 0, 1, 1, u, Component.literal("Dawn Mods"), "edit_mods", null, 16, true,
			input -> Minecraft.getInstance().gui.setScreen(new DawnMenuScreen(screen))));
		items.add(new DawnButton(DawnButton.Kind.ITEM, 0, 0, 1, 1, u, Component.literal("Original Pause Menu"), "list", null, 16, true, input -> {
			skipNextPause = true;
			Minecraft.getInstance().gui.setScreen(new PauseScreen(true));
		}));
		layoutItems(items, width, u, addList::add);
		return true;
	}

	private static String pauseIcon(String key) {
		switch (key) {
			case "menu.returnToGame":
				return "arrow_left";
			case "gui.advancements":
				return "list";
			case "gui.stats":
				return "stats";
			case "menu.options":
				return "settings";
			case "menu.multiplayerOptions.button":
			case "menu.shareToLan":
				return "multiplayer";
			case "menu.disconnect":
			case "menu.returnToMenu":
			case "menu.savingLevel":
				return "close";
			default:
				return null;
		}
	}

	/** Hook: {@code PauseScreen.extractBackground}: Dawn's 90% primary-bg -> edge gradient. */
	public static void renderPauseBackground(GuiGraphicsExtractor g, int width, int height) {
		try {
			renderPauseBackgroundImpl(g, width, height);
		} catch (RuntimeException ignored) {
		}
	}

	private static void renderPauseBackgroundImpl(GuiGraphicsExtractor g, int width, int height) {
		g.fillGradient(0, 0, width, height, 0xE60D0F12, 0xE6000000);
		DawnUi.image(g, "logo_gold", (width - logoSize[0]) / 2, logoTop, logoSize[0], logoSize[1], 520, 189);
	}

	/** Hook: {@code PauseScreen.extractRenderState}, after the widgets. */
	public static void renderPauseOverlay(GuiGraphicsExtractor g) {
		try {
			renderPauseOverlayImpl(g);
		} catch (RuntimeException ignored) {
		}
	}

	private static void renderPauseOverlayImpl(GuiGraphicsExtractor g) {
		g.nextStratum();
		for (DawnButton b : ITEMS) {
			b.extractItemTooltip(g);
		}
	}

	// ------------------------------------------------------------------ shared

	private static SimpleDateFormat dateFormat;
	private static SimpleDateFormat timeFormat;

	/** The mod menu's date-time block text (settings.css .date-time-block). */
	public static String[] dateTime() {
		try {
			if (dateFormat == null) {
				dateFormat = new SimpleDateFormat("EEE, MMM d");
				timeFormat = new SimpleDateFormat("h:mm a");
			}
			Date now = new Date();
			return new String[] {dateFormat.format(now).toUpperCase(), timeFormat.format(now)};
		} catch (RuntimeException e) {
			return new String[] {"", ""};
		}
	}
}
