package com.abelian.litebettica.client;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.abelian.litebettica.client.api.Litematica;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.render.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Litematica's schematic info, moved out of the right hand column into a strip under the file
 * list, so the list gets the whole width and the info never squeezes it.
 *
 * <p>Same box and the same two text colours Litematica uses for its own info panel; only the
 * position and the amount of detail are new: "简" is one summary line, "繁" is the label/value
 * list. The strip grows with the window and shrinks the list instead of overlapping it.
 */
public final class InfoWindow {
	private static final int COMPACT_HEIGHT = 30;
	private static final int DETAIL_MAX = 92;
	private static final int DETAIL_MIN = 50;
	/** The list never gives up more than this to the strip. */
	private static final int MIN_LIST = 80;
	public static final int GAP = 4;

	private static final int LABEL = 0xFFC0C0C0;
	private static final int VALUE = 0xFFE8E8E8;
	private static final int ROW = 12;
	private static final SimpleDateFormat DATE = new SimpleDateFormat("yyyy-MM-dd HH:mm");

	private InfoWindow() {
	}

	public static boolean detailed() {
		return LitebetticaConfig.get().infoDetailed;
	}

	/** As tall as the window allows, so a short screen still gets a few field lines. */
	public static int height() {
		if (!detailed()) {
			return COMPACT_HEIGHT;
		}
		int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		int room = screenHeight - 70 - Chrome.TOP_SHIFT - GAP - MIN_LIST;
		return Math.max(DETAIL_MIN, Math.min(DETAIL_MAX, room));
	}

	/** Strip height plus the gap between it and the list. */
	public static int block() {
		return height() + GAP;
	}

	/** The height the browser widget gets, so the strip fits between list and bottom buttons. */
	public static int listHeight(int screenHeight) {
		return screenHeight - 70 - Chrome.TOP_SHIFT - block();
	}

	public static void toggle() {
		LitebetticaConfig.get().infoDetailed = !LitebetticaConfig.get().infoDetailed;
		LitebetticaConfig.save();
	}

	public static Browser.Rect rect(Object browser) {
		Browser.Bounds bounds = Browser.bounds(browser);
		return new Browser.Rect(bounds.x(), bounds.y() + bounds.browserHeight() + GAP, bounds.totalWidth(),
				height());
	}

	public static void draw(GuiGraphics graphics, Object browser, DirectoryEntry entry) {
		Browser.Rect rect = rect(browser);
		RenderUtils.drawOutlinedBox(graphics, rect.x(), rect.y(), rect.width(), rect.height(), 0xA0000000,
				GuiBase.COLOR_HORIZONTAL_BAR);

		if (entry == null) {
			graphics.drawString(Minecraft.getInstance().font, "未选择投影", rect.x() + 6, rect.y() + 6, LABEL, false);
			return;
		}
		if (!detailed()) {
			line(graphics, rect, entry);
			return;
		}
		details(graphics, rect, entry);
	}

	/** "简": name on the left, the facts next to it. */
	private static void line(GuiGraphics graphics, Browser.Rect rect, DirectoryEntry entry) {
		String name = strip(displayName(entry));
		int y = rect.y() + 4;
		graphics.drawString(Minecraft.getInstance().font, name, rect.x() + 6, y, VALUE, false);
		int width = Minecraft.getInstance().font.width(name);
		String summary = summary(entry);
		int room = rect.width() - width - 24;
		if (summary.isEmpty() || room < 20) {
			return;
		}
		String text = Minecraft.getInstance().font.plainSubstrByWidth(summary, room);
		graphics.drawString(Minecraft.getInstance().font, text, rect.x() + 12 + width, y, LABEL, false);
	}

	/** "繁": label/value pairs in two columns, as many as the strip has room for. */
	private static void details(GuiGraphics graphics, Browser.Rect rect, DirectoryEntry entry) {
		File file = entry.getFullPath().toFile();
		Litematica.Meta meta = file.isDirectory() ? null : Litematica.meta(file.toPath());

		List<String[]> rows = new ArrayList<>();
		if (meta != null) {
			rows.add(new String[] {"名称", meta.name()});
			rows.add(new String[] {"作者", meta.author()});
			rows.add(new String[] {"创建", time(meta.created())});
			rows.add(new String[] {"修改", time(meta.modified())});
			rows.add(new String[] {"尺寸", size3(meta.sizeX(), meta.sizeY(), meta.sizeZ())});
			rows.add(new String[] {"方块", meta.blocks() > 0 ? String.valueOf(meta.blocks()) : ""});
			rows.add(new String[] {"体积", volume(meta)});
			rows.add(new String[] {"文件", bytes(file.length())});
		} else {
			rows.add(new String[] {"名称", displayName(entry)});
			rows.add(new String[] {"类型", file.isDirectory() ? "文件夹" : "投影文件"});
			rows.add(new String[] {"内容", file.isDirectory() ? itemCount(file) + " 项" : bytes(file.length())});
			rows.add(new String[] {"修改", time(file.lastModified())});
		}

		int columnWidth = Math.max(120, rect.width() / 2);
		int perColumn = Math.max(1, (rect.height() - 6) / ROW);
		int labelRoom = 30;
		for (int i = 0; i < rows.size(); i++) {
			int column = i / perColumn;
			int row = i % perColumn;
			int x = rect.x() + 7 + column * columnWidth;
			int y = rect.y() + 4 + row * ROW;
			if (x + 60 > rect.x() + rect.width()) {
				break;
			}
			String[] pair = rows.get(i);
			graphics.drawString(Minecraft.getInstance().font, pair[0], x, y, LABEL, false);
			String value = pair[1] == null ? "" : pair[1];
			int room = columnWidth - labelRoom - 10;
			graphics.drawString(Minecraft.getInstance().font,
					Minecraft.getInstance().font.plainSubstrByWidth(value, room), x + labelRoom, y, VALUE, false);
		}
	}

	private static String displayName(DirectoryEntry entry) {
		File file = entry.getFullPath().toFile();
		if (file.isDirectory()) {
			return file.getName() + "/";
		}
		Litematica.Meta meta = Litematica.meta(file.toPath());
		if (meta != null && meta.name() != null && !meta.name().isBlank()) {
			return meta.name();
		}
		return entry.getName();
	}

	private static String summary(DirectoryEntry entry) {
		File file = entry.getFullPath().toFile();
		if (file.isDirectory()) {
			return itemCount(file) + " 项";
		}
		Litematica.Meta meta = Litematica.meta(file.toPath());
		StringBuilder text = new StringBuilder();
		if (meta != null) {
			if (meta.author() != null && !meta.author().isBlank()) {
				text.append(meta.author()).append(" · ");
			}
			if (meta.sizeX() != 0 || meta.sizeY() != 0 || meta.sizeZ() != 0) {
				text.append(size3(meta.sizeX(), meta.sizeY(), meta.sizeZ())).append(" · ");
			}
			if (meta.blocks() > 0) {
				text.append(meta.blocks()).append(" 方块 · ");
			}
		}
		text.append(bytes(file.length())).append(" · ").append(ago(file.lastModified()));
		return text.toString();
	}

	private static String size3(int x, int y, int z) {
		return x == 0 && y == 0 && z == 0 ? "" : x + " × " + y + " × " + z;
	}

	private static String volume(Litematica.Meta meta) {
		if (meta.sizeX() == 0 || meta.sizeY() == 0 || meta.sizeZ() == 0) {
			return "";
		}
		return String.valueOf((long) meta.sizeX() * meta.sizeY() * meta.sizeZ());
	}

	private static String strip(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}

	private static String time(long millis) {
		return millis <= 0L ? "" : DATE.format(new Date(millis));
	}

	private static int itemCount(File dir) {
		String[] names = dir.list();
		return names == null ? 0 : names.length;
	}

	private static String bytes(long bytes) {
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
		if (delta < 3_600_000L) {
			return Math.max(1, delta / 60_000L) + " 分钟前";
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
