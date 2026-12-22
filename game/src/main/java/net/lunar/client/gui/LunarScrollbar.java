package net.lunar.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Slim Lunar-style scrollbar that can be dragged with the mouse (not only scrolled
 * with a wheel or touchpad). Clicking the track jumps the thumb there and keeps
 * dragging; the hit area is wider than the drawn bar so it is easy to grab.
 */
public final class LunarScrollbar {
	private static final int WIDTH = 3;
	private static final int GRAB_PAD = 4;

	private int x;
	private int top;
	private int bottom;
	private int max;
	private boolean dragging;
	private double grabOffset;

	/** Position the bar: x of the drawn bar, track top/bottom, and the scroll range (0 = no bar). */
	public void layout(int x, int top, int bottom, int max) {
		this.x = x;
		this.top = top;
		this.bottom = bottom;
		this.max = Math.max(0, max);
		if (this.max == 0) {
			dragging = false;
		}
	}

	private int trackH() {
		return Math.max(1, bottom - top);
	}

	private int thumbH() {
		int h = trackH();
		return Math.min(h, Math.max(16, (int) ((long) h * h / (h + max))));
	}

	private int thumbY(float scroll) {
		float t = max == 0 ? 0f : Math.max(0f, Math.min(1f, scroll / max));
		return top + Math.round((trackH() - thumbH()) * t);
	}

	public boolean isDragging() {
		return dragging;
	}

	public boolean inside(double mx, double my) {
		return max > 0 && mx >= x - GRAB_PAD && mx < x + WIDTH + GRAB_PAD && my >= top && my < bottom;
	}

	public void render(GuiGraphicsExtractor g, float scroll, int mouseX, int mouseY) {
		if (max <= 0) {
			return;
		}
		boolean hot = dragging || inside(mouseX, mouseY);
		LunarTheme.roundRect(g, x, top, WIDTH, trackH(), 1, hot ? 0x33FFFFFF : 0x1FFFFFFF);
		LunarTheme.roundRect(g, x, thumbY(scroll), WIDTH, thumbH(), 1, hot ? 0xD0FFFFFF : 0x80FFFFFF);
	}

	/** Start a drag if the press is on the bar; returns the new scroll value, or -1 if not on the bar. */
	public int press(double mx, double my, float scroll) {
		if (!inside(mx, my)) {
			return -1;
		}
		int ty = thumbY(scroll);
		grabOffset = (my >= ty && my < ty + thumbH()) ? my - ty : thumbH() / 2.0;
		dragging = true;
		return drag(my);
	}

	/** Scroll value for the mouse at my while dragging. */
	public int drag(double my) {
		int span = trackH() - thumbH();
		if (span <= 0) {
			return 0;
		}
		double t = (my - grabOffset - top) / span;
		t = Math.max(0.0, Math.min(1.0, t));
		return (int) Math.round(t * max);
	}

	public void release() {
		dragging = false;
	}
}
