package com.abelian.litebettica.client;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.render.RenderUtils;
import net.minecraft.client.Minecraft;

/**
 * The child window of a collapsed schematic group.
 *
 * <p>Opening a group narrows the file list by {@link #GAP} and this window takes the freed space
 * next to it - the list folds inward instead of being covered, and the info strip keeps showing
 * the schematic that is selected. A click only <em>selects</em> a version (the normal Litematica
 * selection), so the original bottom buttons still decide what happens.
 */
public final class VersionPanel {
	public static final int WIDTH = 152;
	public static final int GAP = WIDTH + 6;
	private static final int ROW = 14;
	private static final int HEADER = 13;
	private static final int BORDER = 0xFF505050;
	private static final int TITLE = 0xFFB0B0B0;
	private static final int TEXT = 0xFFD0D0D0;
	private static final int HOVER = 0x30FFFFFF;
	private static final int SELECTED_FILL = 0x806A6A6A;

	private static final Map<Object, GroupEntry> OPEN = new WeakHashMap<>();
	private static final Map<Object, Path> SELECTED = new WeakHashMap<>();
	private static final Map<Object, Integer> SCROLL = new WeakHashMap<>();

	private VersionPanel() {
	}

	public static GroupEntry current(Object browser) {
		return OPEN.get(browser);
	}

	public static void toggle(Object browser, GroupEntry group) {
		if (OPEN.get(browser) == group) {
			OPEN.remove(browser);
			SELECTED.remove(browser);
		} else {
			OPEN.put(browser, group);
			SELECTED.remove(browser);
		}
		SCROLL.remove(browser);
		relayout(browser);
	}

	public static void close(Object browser) {
		if (OPEN.remove(browser) != null) {
			SELECTED.remove(browser);
			SCROLL.remove(browser);
			relayout(browser);
		}
	}

	/** Re-runs the browser layout so the narrowed width takes effect immediately. */
	public static void relayout(Object browser) {
		Browser.Bounds bounds = Browser.bounds(browser);
		int height = InfoWindow.listHeight(Minecraft.getInstance().getWindow().getGuiScaledHeight());
		Browser.relayout(browser, bounds.totalWidth(), height);
	}

	private static int left(Object browser) {
		Browser.Bounds bounds = Browser.bounds(browser);
		return bounds.x() + bounds.totalWidth() - WIDTH - 4;
	}

	private static int top(Object browser) {
		return Browser.bounds(browser).y();
	}

	private static int height(Object browser) {
		return Browser.bounds(browser).browserHeight();
	}

	private static int visibleRows(Object browser) {
		return Math.max(1, (height(browser) - HEADER - 2) / ROW);
	}

	private static int members(Object browser) {
		GroupEntry group = OPEN.get(browser);
		return group == null ? 0 : group.members().size();
	}

	private static int scroll(Object browser) {
		int max = Math.max(0, members(browser) - visibleRows(browser));
		Integer value = SCROLL.get(browser);
		return value == null ? 0 : Math.min(max, Math.max(0, value));
	}

	/** Mouse wheel over the child window scrolls the version list instead of the browser. */
	public static boolean wheel(Object browser, double amount) {
		if (OPEN.get(browser) == null) {
			return false;
		}
		int max = Math.max(0, members(browser) - visibleRows(browser));
		if (max == 0) {
			return true;
		}
		int next = scroll(browser) - (int) Math.signum(amount) * 2;
		SCROLL.put(browser, Math.min(max, Math.max(0, next)));
		return true;
	}

	private static int rowIndexAt(Object browser, double mouseX, double mouseY) {
		GroupEntry group = OPEN.get(browser);
		if (group == null) {
			return -1;
		}
		int x = left(browser);
		int y = top(browser);
		if (mouseX < x || mouseX > x + WIDTH || mouseY < y + HEADER || mouseY > y + height(browser)) {
			return -1;
		}
		int index = (int) ((mouseY - y - HEADER) / ROW) + scroll(browser);
		return index >= 0 && index < group.members().size() ? index : -1;
	}

	public static void render(GuiContext graphics, Object browser) {
		GroupEntry group = OPEN.get(browser);
		if (group == null) {
			return;
		}
		int x = left(browser);
		int y = top(browser);
		int h = height(browser);
		int hovered = hovered(browser);
		int scrolled = scroll(browser);
		Path selected = SELECTED.get(browser);

		RenderUtils.drawOutlinedBox(graphics, x, y, WIDTH, h, 0xA0000000, BORDER);
		graphics.drawString(Minecraft.getInstance().font, "版本 " + group.members().size(), x + 4, y + 3, TITLE,
				false);
		graphics.fill(x + 2, y + HEADER - 1, x + WIDTH - 2, y + HEADER, 0x40FFFFFF);

		List<File> members = group.members();
		for (int i = 0; i < visibleRows(browser); i++) {
			int index = i + scrolled;
			if (index >= members.size()) {
				break;
			}
			int rowY = y + HEADER + i * ROW;
			File file = members.get(index);
			boolean isSelected = selected != null && selected.equals(file.toPath());
			if (isSelected) {
				graphics.fill(x + 1, rowY, x + WIDTH - 1, rowY + ROW, SELECTED_FILL);
			} else if (index == hovered) {
				graphics.fill(x + 1, rowY, x + WIDTH - 1, rowY + ROW, HOVER);
			}
			String label = Minecraft.getInstance().font.plainSubstrByWidth(file.getName(), WIDTH - 10);
			graphics.drawString(Minecraft.getInstance().font, label, x + 5, rowY + 3,
					isSelected ? 0xFFFFFFFF : TEXT, false);
		}

		int max = Math.max(0, members.size() - visibleRows(browser));
		if (max > 0) {
			int trackX = x + WIDTH - 3;
			int trackY = y + HEADER + 1;
			int trackH = h - HEADER - 3;
			graphics.fill(trackX, trackY, trackX + 1, trackY + trackH, 0x30FFFFFF);
			int thumbH = Math.max(10, trackH * visibleRows(browser) / members.size());
			int thumbY = trackY + (trackH - thumbH) * scrolled / max;
			graphics.fill(trackX - 1, thumbY, trackX + 2, thumbY + thumbH, 0x80FFFFFF);
		}
	}

	private static int hovered(Object browser) {
		Minecraft mc = Minecraft.getInstance();
		double scaleX = (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getWidth();
		double scaleY = (double) mc.getWindow().getGuiScaledHeight() / mc.getWindow().getHeight();
		return rowIndexAt(browser, mc.mouseHandler.xpos() * scaleX, mc.mouseHandler.ypos() * scaleY);
	}

	/** True when the point is inside the open child window. */
	public static boolean contains(Object browser, int mouseX, int mouseY) {
		if (OPEN.get(browser) == null) {
			return false;
		}
		int x = left(browser);
		int y = top(browser);
		return mouseX >= x && mouseX <= x + WIDTH && mouseY >= y && mouseY <= y + height(browser);
	}

	/** Selects the clicked version in the browser (no auto load). Returns true when handled. */
	public static boolean click(Object browser, int mouseX, int mouseY) {
		GroupEntry group = OPEN.get(browser);
		if (group == null || !contains(browser, mouseX, mouseY)) {
			return false;
		}
		int index = rowIndexAt(browser, mouseX, mouseY);
		if (index < 0) {
			return true;
		}
		File file = group.members().get(index);
		Path path = file.toPath();
		DirectoryEntry row = group.select(file);
		SELECTED.put(browser, path);
		selectInBrowser(browser, group, row, path);
		return true;
	}

	/**
	 * Puts the picked version into the list in place of the collapsed row - a DirectoryEntry is a
	 * final record now, so the row cannot simply change the file it stands for - and mirrors that
	 * into Litematica's own selection so its buttons and the info strip follow.
	 */
	private static void selectInBrowser(Object browser, GroupEntry group, DirectoryEntry row, Path path) {
		try {
			@SuppressWarnings("unchecked")
			List<DirectoryEntry> entries = (List<DirectoryEntry>) (List<?>) ((com.abelian.litebettica.mixin.WidgetListBaseAccessor) browser)
					.litebettica$listContents();
			int index = -1;
			for (int i = 0; i < entries.size(); i++) {
				if (entries.get(i).getFullPath().equals(row.getFullPath())) {
					index = i;
					break;
				}
			}
			if (index < 0) {
				return;
			}
			entries.set(index, row);
			relayout(browser);
			java.lang.reflect.Method set = null;
			for (Class<?> type = browser.getClass(); type != null && set == null; type = type.getSuperclass()) {
				try {
					set = type.getDeclaredMethod("setLastSelectedEntry", Object.class, int.class);
				} catch (NoSuchMethodException ignored) {
				}
			}
			if (set != null) {
				set.setAccessible(true);
				set.invoke(browser, row, index);
			}
		} catch (Throwable ignored) {
		}
	}
}
