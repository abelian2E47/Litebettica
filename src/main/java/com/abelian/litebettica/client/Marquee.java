package com.abelian.litebettica.client;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Windows style rubber band selection: a left press that is dragged (or, when it started on empty
 * space, just held for a moment) turns into a selection rectangle, and everything it touches is
 * selected when the button is released.
 *
 * <p>The drag is polled from the render pass, because MaLiLib's list widget never receives mouse
 * drag events.
 */
public final class Marquee {
	private static final long HOLD_MS = 160L;
	private static final int DRAG_PX = 3;
	private static final int FILL = 0x302B8CFF;
	private static final int EDGE = 0xB0FFFFFF;

	private static Object screen;
	private static Object browser;
	private static int startX;
	private static int startY;
	private static int currentX;
	private static int currentY;
	private static long startTime;
	private static boolean active;
	private static boolean holdAllowed;
	/** Set once a band actually replaced the selection; a plain click stays a plain click. */
	private static boolean applied;

	private Marquee() {
	}

	/** Arms the band for a press at {@code (mouseX, mouseY)}. */
	public static void press(Object gui, Object list, int mouseX, int mouseY, boolean allowHold) {
		screen = gui;
		browser = list;
		startX = mouseX;
		startY = mouseY;
		currentX = mouseX;
		currentY = mouseY;
		startTime = System.currentTimeMillis();
		active = false;
		applied = false;
		holdAllowed = allowHold;
	}

	public static boolean isActive() {
		return active && screen != null;
	}

	/** Called once per rendered frame; starts the band and follows the mouse. */
	public static void tick(int mouseX, int mouseY) {
		if (screen == null) {
			return;
		}
		if (Minecraft.getInstance().screen != screen) {
			cancel();
			return;
		}
		if (!leftDown()) {
			finish();
			return;
		}
		currentX = mouseX;
		currentY = mouseY;
		if (active) {
			return;
		}
		boolean held = holdAllowed && System.currentTimeMillis() - startTime >= HOLD_MS;
		boolean dragged = Math.abs(currentX - startX) >= DRAG_PX || Math.abs(currentY - startY) >= DRAG_PX;
		if (held || dragged) {
			active = true;
		}
	}

	/**
	 * Ends the gesture: applies the band when it really was one. Returns true when the selection
	 * was replaced, i.e. when the press must not be treated as a normal click.
	 */
	public static boolean finish() {
		if (screen == null) {
			return applied;
		}
		if (active) {
			applySelection();
			applied = true;
		}
		cancel();
		return applied;
	}

	public static void render(GuiGraphics graphics) {
		if (!isActive()) {
			return;
		}
		int x1 = Math.min(startX, currentX);
		int y1 = Math.min(startY, currentY);
		int x2 = Math.max(startX, currentX);
		int y2 = Math.max(startY, currentY);
		if (x2 - x1 < 2) {
			x1--;
			x2++;
		}
		if (y2 - y1 < 2) {
			y1--;
			y2++;
		}
		graphics.fill(x1, y1, x2, y2, FILL);
		graphics.renderOutline(x1, y1, Math.max(1, x2 - x1), Math.max(1, y2 - y1), EDGE);
	}

	private static void cancel() {
		screen = null;
		browser = null;
		active = false;
		holdAllowed = false;
	}

	private static void applySelection() {
		if (browser == null) {
			return;
		}
		int x1 = Math.min(startX, currentX);
		int y1 = Math.min(startY, currentY);
		int x2 = Math.max(startX, currentX);
		int y2 = Math.max(startY, currentY);
		if (x2 - x1 < 2) {
			x1--;
			x2++;
		}
		if (y2 - y1 < 2) {
			y1--;
			y2++;
		}

		List<Path> picked = new ArrayList<>();
		for (Browser.Row row : Browser.rows(browser)) {
			boolean hit = row.x() < x2 && row.x() + row.width() > x1
					&& row.y() < y2 && row.y() + row.height() > y1;
			if (!hit) {
				continue;
			}
			for (Path path : Browser.paths(row.entry())) {
				if (!picked.contains(path)) {
					picked.add(path);
				}
			}
		}
		Selection.set(picked);
		if (picked.isEmpty()) {
			Browser.clearSelection(browser);
		} else {
			Selection.setAnchor(picked.get(0));
		}
	}

	private static boolean leftDown() {
		Minecraft mc = Minecraft.getInstance();
		return GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
	}
}
