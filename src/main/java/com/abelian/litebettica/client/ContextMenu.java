package com.abelian.litebettica.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A small Windows style popup menu, drawn on top of Litematica's schematic browser.
 *
 * <p>It is a plain value object: the caller builds the item list when the menu is opened, this
 * class only knows how to lay it out, draw it, hit test it and run the clicked item.
 */
public final class ContextMenu {
	private static final int ITEM_HEIGHT = 13;
	private static final int SEPARATOR_HEIGHT = 6;
	private static final int PAD = 3;
	private static final int MIN_WIDTH = 96;

	private static final int BG = 0xF00E0E0E;
	private static final int BORDER = 0xFF9AA0A6;
	private static final int HOVER = 0x35FFFFFF;
	private static final int TEXT = 0xFFEDEDED;
	private static final int TEXT_DISABLED = 0xFF767676;
	private static final int SEPARATOR = 0x55FFFFFF;

	public record Item(String label, boolean enabled, Runnable action) {
		public static Item of(String label, Runnable action) {
			return new Item(label, true, action);
		}

		public static Item of(String label, boolean enabled, Runnable action) {
			return new Item(label, enabled, action);
		}

		public static Item off(String label) {
			return new Item(label, false, null);
		}

		public static Item separator() {
			return new Item(null, false, null);
		}
	}

	private static final List<Item> ITEMS = new ArrayList<>();
	private static final List<Integer> TOPS = new ArrayList<>();
	private static Object screen;
	private static int x;
	private static int y;
	private static int width;
	private static int height;

	private ContextMenu() {
	}

	public static boolean isOpen() {
		if (ITEMS.isEmpty()) {
			return false;
		}
		if (screen != null && Minecraft.getInstance().screen != screen) {
			close();
			return false;
		}
		return true;
	}

	/** Opens the menu with its top left corner exactly at the cursor, pushed in only at screen edges. */
	public static void open(Object gui, List<Item> items, int mouseX, int mouseY) {
		close();
		for (Item item : items) {
			if (item != null) {
				ITEMS.add(item);
			}
		}
		if (ITEMS.isEmpty()) {
			return;
		}
		screen = gui;

		Minecraft mc = Minecraft.getInstance();
		int w = MIN_WIDTH;
		for (Item item : ITEMS) {
			if (item.label() != null) {
				w = Math.max(w, mc.font.width(item.label()) + 24);
			}
		}

		int cursor = PAD;
		for (Item item : ITEMS) {
			TOPS.add(cursor);
			cursor += item.label() == null ? SEPARATOR_HEIGHT : ITEM_HEIGHT;
		}
		width = w;
		height = cursor + PAD;

		int maxX = Math.max(2, mc.getWindow().getGuiScaledWidth() - width - 2);
		int maxY = Math.max(2, mc.getWindow().getGuiScaledHeight() - height - 2);
		x = Math.min(Math.max(mouseX, 2), maxX);
		y = Math.min(Math.max(mouseY, 2), maxY);
	}

	public static void close() {
		ITEMS.clear();
		TOPS.clear();
		screen = null;
	}

	/**
	 * Runs the item under the cursor. Returns true when the click belonged to the menu; a click
	 * outside it only closes the menu and is then handled normally by the browser.
	 */
	public static boolean click(int mouseX, int mouseY) {
		if (!isOpen()) {
			return false;
		}
		if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) {
			close();
			return false;
		}
		for (int i = 0; i < ITEMS.size(); i++) {
			Item item = ITEMS.get(i);
			if (item.label() == null) {
				continue;
			}
			int top = y + TOPS.get(i);
			if (mouseY < top || mouseY >= top + ITEM_HEIGHT) {
				continue;
			}
			Runnable action = item.enabled() ? item.action() : null;
			close();
			if (action != null) {
				action.run();
			}
			return true;
		}
		return true;
	}

	public static void render(GuiGraphics graphics, int mouseX, int mouseY) {
		if (!isOpen()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		graphics.fill(x, y, x + width, y + height, BG);
		graphics.renderOutline(x, y, width, height, BORDER);

		for (int i = 0; i < ITEMS.size(); i++) {
			Item item = ITEMS.get(i);
			int top = y + TOPS.get(i);
			if (item.label() == null) {
				int mid = top + SEPARATOR_HEIGHT / 2;
				graphics.fill(x + 5, mid, x + width - 5, mid + 1, SEPARATOR);
				continue;
			}
			boolean hover = mouseX >= x && mouseX < x + width && mouseY >= top && mouseY < top + ITEM_HEIGHT;
			if (hover && item.enabled()) {
				graphics.fill(x + 2, top, x + width - 2, top + ITEM_HEIGHT, HOVER);
			}
			int color = item.enabled() ? (hover ? 0xFFFFFFFF : TEXT) : TEXT_DISABLED;
			graphics.drawString(mc.font, item.label(), x + 8, top + 3, color, false);
		}
	}
}
