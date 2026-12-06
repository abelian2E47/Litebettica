package com.abelian.litebettica.client;

import java.io.File;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The small visual marks the manager puts on a row, so state is visible instead of being
 * announced with a chat style message: a selection wash, the cut tint, and a tiny clipboard
 * glyph at the end of the file name of everything that is on the clipboard.
 *
 * <p>Plus the size / age of a file, or the child count of a folder, right aligned at the end of
 * the row - Litematica's own rows only show the name.
 */
public final class RowBadges {
	/** Width of the clipboard badge, including its 1px plate. */
	public static final int MARK_WIDTH = 9;

	private static final int SELECT_FILL = 0x553A7BD5;
	private static final int SELECT_BAR = 0xFF5B9BFF;
	private static final int CUT_FILL = 0x33FF9F1C;
	private static final int CUT_BAR = 0xFFFFB300;
	private static final int PLATE = 0xB0101014;
	private static final int COPY_MARK = 0xFFAECBEB;
	private static final int COPY_INK = 0xFF202838;
	private static final int CUT_MARK = 0xFFFFB300;
	private static final int CUT_INK = 0xFF2A1B00;
	private static final int META = 0xFFB0B0B0;



	private RowBadges() {
	}

	public static void selected(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, SELECT_FILL);
		graphics.fill(x, y, x + 2, y + height, SELECT_BAR);
	}

	public static void cut(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, CUT_FILL);
		graphics.fill(x, y, x + 2, y + height, CUT_BAR);
	}

	/** Clipboard glyph at the end of the name: amber for cut entries, muted blue for copies. */
	public static void clipboard(GuiGraphics graphics, int rowX, int rowWidth, int centerY, boolean cut) {
		if (rowWidth < MARK_WIDTH + 24) {
			return;
		}
		int color = cut ? CUT_MARK : COPY_MARK;
		int ink = cut ? CUT_INK : COPY_INK;
		int x = rowX + rowWidth - MARK_WIDTH - 2;
		int y = centerY - 4;
		// plate: keeps the glyph readable when a long file name runs underneath it
		graphics.fill(x - 1, y - 1, x + 6, y + 9, PLATE);
		graphics.fill(x + 1, y, x + 4, y + 1, color);
		graphics.fill(x, y + 1, x + 5, y + 8, color);
		graphics.fill(x + 1, y + 3, x + 4, y + 4, ink);
		graphics.fill(x + 1, y + 5, x + 4, y + 6, ink);
	}

	/** Size and age of a file, or the item count of a folder, when the row is wide enough. */
	public static void meta(GuiGraphics graphics, DirectoryEntry entry, int rowX, int rowWidth, int centerY,
			boolean clipboardMark) {
		if (entry == null || rowWidth < 190) {
			return;
		}
		File file = entry.getFullPath().toFile();
		String text;
		GroupEntry group = GroupEntry.of(entry);
		if (group != null) {
			text = group.members().size() + " 个版本";
		} else if (file.isDirectory()) {
			String[] names = file.list();
			text = (names == null ? 0 : names.length) + " 项";
		} else {
			text = size(file.length());
			if (rowWidth >= 300) {
				text += " · " + ago(file.lastModified());
			}
		}

		net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
		int x = rowX + rowWidth - 8 - (clipboardMark ? MARK_WIDTH + 2 : 0) - font.width(text);
		if (x > rowX + rowWidth / 3) {
			graphics.drawString(font, text, x, centerY - 4, META, false);
		}
	}

	private static String size(long bytes) {
		if (bytes < 1024L) {
			return bytes + " B";
		}
		if (bytes < 1024L * 1024L) {
			return String.format("%.1f KB", bytes / 1024.0);
		}
		return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
	}

	private static String ago(long millis) {
		if (millis <= 0L) {
			return "";
		}
		long delta = System.currentTimeMillis() - millis;
		if (delta < 60_000L) {
			return "刚刚";
		}
		if (delta < 3_600_000L) {
			return (delta / 60_000L) + " 分钟前";
		}
		if (delta < 86_400_000L) {
			return (delta / 3_600_000L) + " 小时前";
		}
		if (delta < 30L * 86_400_000L) {
			return (delta / 86_400_000L) + " 天前";
		}
		return (delta / (30L * 86_400_000L)) + " 个月前";
	}
}
