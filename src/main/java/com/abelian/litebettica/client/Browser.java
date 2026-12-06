package com.abelian.litebettica.client;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.abelian.litebettica.client.api.Litematica;
import com.abelian.litebettica.mixin.WidgetListBaseAccessor;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiListBase;
import fi.dy.masa.malilib.gui.Message.MessageType;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Everything this addon needs to know about Litematica's/MaLiLib's browser: the list widget, the
 * directory it shows, the on screen rectangle of every visible row and the current selection.
 *
 * <p>All of it is reflective on purpose (see {@link Litematica}); only the GUI classes owned by
 * this addon and the public MaLiLib/Litematica APIs are linked statically.
 */
public final class Browser {
	private Browser() {
	}

	/** One visible row: the browser entry plus the screen rectangle MaLiLib gave its widget. */
	public record Row(DirectoryEntry entry, int x, int y, int width, int height) {
		public boolean contains(int mouseX, int mouseY) {
			return mouseX >= this.x() && mouseX < this.x() + this.width()
					&& mouseY >= this.y() && mouseY < this.y() + this.height();
		}
	}

	/** Where the browser widget put its list: origin, total width and the entry area height. */
	public record Bounds(int x, int y, int totalWidth, int browserHeight) {
	}

	/** A screen rectangle. */
	public record Rect(int x, int y, int width, int height) {
		public boolean contains(int mouseX, int mouseY) {
			return mouseX >= this.x() && mouseX < this.x() + this.width()
					&& mouseY >= this.y() && mouseY < this.y() + this.height();
		}
	}

	private static Method listGetter;

	public static WidgetFileBrowserBase list(Object gui) {
		if (gui instanceof WidgetFileBrowserBase browser) {
			return browser;
		}
		// cheap fast path: this runs once per rendered frame for every MaLiLib screen
		if (!(gui instanceof GuiListBase)) {
			return null;
		}
		try {
			Method method = listGetter;
			if (method == null) {
				method = GuiListBase.class.getDeclaredMethod("getListWidget");
				method.setAccessible(true);
				listGetter = method;
			}
			Object widget = method.invoke(gui);
			return widget instanceof WidgetFileBrowserBase browser ? browser : null;
		} catch (Throwable t) {
			return null;
		}
	}

	/** The screen owning the browser, whichever of the two the caller happens to hold. */
	public static Object owner(Object guiOrBrowser) {
		if (guiOrBrowser instanceof Screen) {
			return guiOrBrowser;
		}
		Screen screen = Minecraft.getInstance().screen;
		return screen != null ? screen : guiOrBrowser;
	}

	public static File currentDir(Object gui) {
		WidgetFileBrowserBase list = list(gui);
		if (list != null && list.getCurrentDirectory() != null) {
			return list.getCurrentDirectory().toFile();
		}
		return Litematica.schematicsDir();
	}

	public static List<DirectoryEntry> entries(Object browser) {
		return Selection.contents(browser);
	}

	/** Rectangles of the rows that are currently visible, in screen coordinates. */
	@SuppressWarnings("unchecked")
	public static List<Row> rows(Object browser) {
		List<Row> rows = new ArrayList<>();
		if (!(browser instanceof WidgetListBaseAccessor accessor)) {
			return rows;
		}
		try {
			for (Object widget : accessor.litebettica$listWidgets()) {
				if (widget instanceof WidgetDirectoryEntry rowWidget) {
					DirectoryEntry entry = rowWidget.getDirectoryEntry();
					if (entry == null) {
						continue;
					}
					rows.add(new Row(entry, rowWidget.getX(), rowWidget.getY(),
							rowWidget.getWidth(), rowWidget.getHeight()));
				}
			}
		} catch (Throwable t) {
			rows.clear();
		}
		return rows;
	}

	/**
	 * True for a point inside the entry list: below the search bar strip, above the browser's
	 * bottom edge and left of the scroll bar. Empty lists have no such region.
	 */
	public static boolean isInEntries(Object browser, int mouseX, int mouseY) {
		Rect area = area(browser);
		if (!area.contains(mouseX, mouseY)) {
			return false;
		}
		List<Row> rows = rows(browser);
		if (rows.isEmpty()) {
			return false;
		}
		int top = Integer.MAX_VALUE;
		int right = 0;
		for (Row row : rows) {
			top = Math.min(top, row.y());
			right = Math.max(right, row.x() + row.width());
		}
		return mouseY >= top && mouseX <= right + 2;
	}

	public static Row rowAt(Object browser, int mouseX, int mouseY) {
		for (Row row : rows(browser)) {
			if (row.contains(mouseX, mouseY)) {
				return row;
			}
		}
		return null;
	}

	/** The list area of the browser widget, used to keep popups and the rubber band inside it. */
	public static Rect area(Object browser) {
		int x = intField(browser, 0, "posX");
		int y = intField(browser, 0, "posY");
		int width = intField(browser, 0, "browserWidth");
		int height = intField(browser, 0, "browserHeight");
		if (width <= 0) {
			width = intField(browser, 0, "totalWidth");
		}
		if (height <= 0) {
			height = intField(browser, 0, "totalHeight");
		}
		return new Rect(x, y, Math.max(60, width), Math.max(40, height));
	}

	public static Bounds bounds(Object browser) {
		return new Bounds(intField(browser, 0, "posX"), intField(browser, 0, "posY"),
				intField(browser, 0, "totalWidth"), intField(browser, 200, "browserHeight"));
	}

	/**
	 * Re-runs the browser's own layout with a new total size, then rebuilds the row widgets so a
	 * width or height change shows up immediately instead of on the next scroll.
	 */
	public static void relayout(Object browser, int totalWidth, int totalHeight) {
		if (browser == null) {
			return;
		}
		try {
			Method setSize = browser.getClass().getMethod("setSize", int.class, int.class);
			setSize.invoke(browser, totalWidth, totalHeight);
		} catch (Throwable ignored) {
		}
		for (Class<?> type = browser.getClass(); type != null; type = type.getSuperclass()) {
			try {
				Method recreate = type.getDeclaredMethod("reCreateListEntryWidgets");
				recreate.setAccessible(true);
				recreate.invoke(browser);
				break;
			} catch (NoSuchMethodException ignored) {
			} catch (Throwable ignored) {
				break;
			}
		}
	}

	/** The real file paths an entry stands for; a collapsed version group expands to its members. */
	public static List<Path> paths(DirectoryEntry entry) {
		List<Path> paths = new ArrayList<>();
		if (entry == null) {
			return paths;
		}
		GroupEntry group = GroupEntry.of(entry);
		if (group != null) {
			for (File file : group.members()) {
				paths.add(file.toPath());
			}
			return paths;
		}
		paths.add(entry.getFullPath());
		return paths;
	}

	/** Multi selection first (the addon's own), then Litematica's own selection. */
	public static List<Path> selectedPaths(Object gui) {
		List<Path> extra = Selection.paths();
		if (!extra.isEmpty()) {
			List<Path> alive = new ArrayList<>();
			for (Path path : extra) {
				if (Files.exists(path)) {
					alive.add(path);
				}
			}
			if (!alive.isEmpty()) {
				return alive;
			}
			Selection.clear();
		}
		List<Path> paths = new ArrayList<>();
		WidgetFileBrowserBase list = list(gui);
		if (list == null) {
			return paths;
		}
		for (DirectoryEntry entry : list.getSelectedEntries()) {
			for (Path path : paths(entry)) {
				if (Files.exists(path) && !paths.contains(path)) {
					paths.add(path);
				}
			}
		}
		if (paths.isEmpty() && list.getLastSelectedEntry() != null) {
			for (Path path : paths(list.getLastSelectedEntry())) {
				if (Files.exists(path)) {
					paths.add(path);
				}
			}
		}
		return paths;
	}

	public static void refresh(Object gui) {
		WidgetFileBrowserBase list = list(gui);
		if (list != null) {
			list.refreshEntries();
		}
	}

	public static void navigate(Object gui, File dir) {
		WidgetFileBrowserBase list = list(gui);
		if (list != null && dir != null) {
			// the selection and the version card belong to the folder that was on screen
			Selection.clear();
			VersionPanel.close(list);
			list.switchToDirectory(dir.toPath());
		}
	}

	/** Drops Litematica's cached schematic metadata so a rewritten file shows up correctly. */
	public static void clearMetadataCache(Object gui) {
		WidgetFileBrowserBase list = list(gui);
		if (list == null) {
			return;
		}
		try {
			list.getClass().getMethod("clearSchematicMetadataCache").invoke(list);
		} catch (Throwable ignored) {
		}
	}

	public static void select(Object browser, DirectoryEntry entry) {
		Selection.select(browser, entry);
	}

	/** Drops Litematica's own selection (the addon's multi selection is cleared separately). */
	public static void clearSelection(Object browser) {
		if (browser instanceof WidgetFileBrowserBase list) {
			try {
				list.clearAllSelections();
			} catch (Throwable ignored) {
			}
		}
	}

	public static void message(Object gui, MessageType type, String text) {
		if (gui instanceof GuiBase base) {
			base.addMessage(type, text);
		}
	}

	public static boolean inTrash(Path path) {
		Path base = Litematica.schematicsDir().toPath().toAbsolutePath().normalize();
		Path abs = path.toAbsolutePath().normalize();
		if (!abs.startsWith(base)) {
			return false;
		}
		Path rel = base.relativize(abs);
		return rel.getNameCount() > 0 && rel.getName(0).toString().equals(com.abelian.litebettica.client.fs.FileOps.TRASH);
	}

	public static int intField(Object target, int fallback, String name) {
		if (target == null) {
			return fallback;
		}
		for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
			try {
				Field field = type.getDeclaredField(name);
				field.setAccessible(true);
				return field.getInt(target);
			} catch (Throwable ignored) {
			}
		}
		return fallback;
	}
}
