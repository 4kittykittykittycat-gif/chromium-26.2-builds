package gg.dawn.eagler.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;

/** Buttons drawn in Dawn's styles (home-link, main-menu-item, featherButton primary/secondary). */
public class DawnButton extends AbstractButton {
	public enum Kind {
		/** Centre home link: gradient block with icon + label (menu.css .home-link). */
		LINK,
		/** Top-right main-menu item: square gradient block with icon and a hover label. */
		ITEM,
		/** featherButton primary (orange), large. */
		PRIMARY,
		/** featherButton secondary. */
		SECONDARY
	}

	private final Kind kind;
	private final java.util.function.Consumer<InputWithModifiers> action;
	private final String icon;
	private final Identifier sprite;
	private final float u;
	private final float fontPx;
	private final boolean bold;

	public DawnButton(Kind kind, int x, int y, int w, int h, float u, Component label, String icon, Identifier sprite, float fontPx, boolean bold,
			java.util.function.Consumer<InputWithModifiers> action) {
		super(x, y, w, h, label);
		this.kind = kind;
		this.action = action;
		this.icon = icon;
		this.sprite = sprite;
		this.u = u;
		this.fontPx = fontPx;
		this.bold = bold;
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		if (this.active) {
			this.action.accept(input);
		}
	}

	private Component shownLabel() {
		return this.bold ? DawnUi.label(this.getMessage().getString().toUpperCase(), true) : this.getMessage();
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		Font font = Minecraft.getInstance().font;
		int x = this.getX();
		int y = this.getY();
		int w = this.getWidth();
		int h = this.getHeight();
		boolean hover = this.active && this.isHoveredOrFocused();
		int textColor = this.active ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL;
		float s = DawnUi.textScale(this.fontPx, this.u);
		Component label = this.shownLabel();
		switch (this.kind) {
			case LINK: {
				DawnUi.gradientBlock(g, x, y, w, h, this.u, hover, false);
				int iconSize = DawnUi.px(20, this.u);
				int gap = DawnUi.px(16, this.u);
				int textW = DawnUi.width(font, label, s);
				boolean hasIcon = this.icon != null || this.sprite != null;
				int total = textW + (hasIcon ? iconSize + gap : 0);
				int cx = x + (w - total) / 2;
				if (hasIcon) {
					this.drawIcon(g, cx, y + (h - iconSize) / 2, iconSize, textColor);
					cx += iconSize + gap;
				}
				DawnUi.text(g, font, label, cx, y + (h - 8 * s) / 2.0F, s, textColor, false);
				break;
			}
			case ITEM: {
				DawnUi.gradientBlock(g, x, y, w, h, this.u, hover, false);
				int iconSize = DawnUi.px(28, this.u);
				this.drawIcon(g, x + (w - iconSize) / 2, y + (h - iconSize) / 2, iconSize, textColor);
				break;
			}
			case PRIMARY: {
				DawnUi.button(g, x, y, w, h, this.u, this.active ? DawnUi.CONTRAST : DawnUi.NEUTRAL, 0x4DF97316, hover);
				DawnUi.textCentered(g, font, label, x + w / 2.0F, y + (h - 8 * s) / 2.0F, s, DawnUi.TEXT, false);
				break;
			}
			default: {
				DawnUi.button(g, x, y, w, h, this.u, hover ? DawnUi.TEXT_15 : DawnUi.SECONDARY_BUTTON, 0x26EDEDED, hover);
				DawnUi.textCentered(g, font, label, x + w / 2.0F, y + (h - 8 * s) / 2.0F, s, hover ? DawnUi.TEXT : DawnUi.SECONDARY_NEUTRAL, false);
				break;
			}
		}
	}

	private void drawIcon(GuiGraphicsExtractor g, int x, int y, int size, int color) {
		if (this.icon != null) {
			DawnUi.icon(g, this.icon, x, y, size, color);
		} else if (this.sprite != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprite, x, y, size, size);
		}
	}

	/** The hover label under a main-menu item (menu.css .item-tooltip), drawn by the screen on top of everything. */
	public void extractItemTooltip(GuiGraphicsExtractor g) {
		if (this.kind != Kind.ITEM || !this.visible || !this.isHovered()) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		float s = DawnUi.textScale(16, this.u);
		Component label = DawnUi.label(this.getMessage().getString().toUpperCase(), true);
		int tw = DawnUi.width(font, label, s);
		int pad = DawnUi.px(12, this.u);
		int th = DawnUi.px(40, this.u);
		int boxW = tw + pad * 2;
		int top = this.getY() + DawnUi.px(76, this.u);
		int left = this.getX() + this.getWidth() / 2 - boxW / 2;
		int screenW = g.guiWidth();
		left = Math.max(2, Math.min(screenW - boxW - 2, left));
		DawnUi.round(g, left, top, boxW, th, DawnUi.px(8, this.u), 0xC0151820);
		DawnUi.text(g, font, label, left + pad, top + (th - 8 * s) / 2.0F, s, DawnUi.TEXT, false);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
