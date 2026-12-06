package com.abelian.litebettica.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.abelian.litebettica.client.fs.FileOps;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The Windows-Explorer-like input layer of the schematic browser: right click context menu,
 * rubber band selection, double click and the keyboard shortcuts.
 *
 * <p>A left press always starts a gesture instead of acting immediately: on release it either
 * becomes a rubber band selection or the normal row click. That is what allows dragging a
 * selection from anywhere in the list, including from a row, and it lets Ctrl/Shift clicks keep
 * their meaning.
 */
public final class ManagerInput {
	private static final long DOUBLE_CLICK_MS = 400L;

	private static Pending pending;
	private static Path lastClickPath;
	private static long lastClickTime;

	private record Pending(Object screen, WidgetFileBrowserBase browser, Browser.Row row,
			boolean ctrl, boolean shift) {
	}

	private ManagerInput() {
	}

	/** Returns true when the press was taken over by the manager layer. */
	public static boolean click(Object gui, int mouseX, int mouseY, int mouseButton) {
		WidgetFileBrowserBase browser = Browser.list(gui);
		if (browser == null) {
			return false;
		}
		if (ContextMenu.isOpen() && ContextMenu.click(mouseX, mouseY)) {
			return true;
		}
		if (mouseButton == 0 && Chrome.click(gui, mouseX, mouseY)) {
			// a breadcrumb segment in the header: navigate instead of touching the list
			return true;
		}

		if (mouseButton == 1) {
			Browser.Row row = Browser.rowAt(browser, mouseX, mouseY);
			if (row == null && !Browser.area(browser).contains(mouseX, mouseY)) {
				return false;
			}
			if (row != null) {
				selectRow(browser, row);
				ContextMenu.open(gui, rowMenu(gui, row), mouseX, mouseY);
			} else {
				ContextMenu.open(gui, backgroundMenu(gui), mouseX, mouseY);
			}
			return true;
		}

		if (mouseButton != 0 || !Browser.isInEntries(browser, mouseX, mouseY)
				|| VersionPanel.contains(browser, mouseX, mouseY)) {
			return false;
		}
		Browser.Row row = Browser.rowAt(browser, mouseX, mouseY);
		Minecraft mc = Minecraft.getInstance();
		pending = new Pending(gui, browser, row, mc.hasControlDown(), mc.hasShiftDown());
		// hold to select only from empty space; from a row a real drag is required, so that a
		// slow click or a Ctrl+click still behaves like a click
		Marquee.press(gui, browser, mouseX, mouseY, row == null);
		return true;
	}

	/** Returns true when the release belonged to a press taken over by the manager layer. */
	public static boolean release(Object gui, int mouseX, int mouseY, int mouseButton) {
		if (mouseButton != 0 || pending == null) {
			return false;
		}
		Pending press = pending;
		pending = null;
		if (press.screen() != gui) {
			// the press belonged to another screen: drop it instead of clicking something here
			return false;
		}

		if (Marquee.finish()) {
			return true;
		}
		if (press.row() == null) {
			Selection.clear();
			Browser.clearSelection(press.browser());
			return true;
		}

		DirectoryEntry entry = press.row().entry();
		List<Path> paths = Browser.paths(entry);
		boolean second = isDoubleClick(paths.isEmpty() ? null : paths.get(0));
		if (second && !press.ctrl() && !press.shift() && paths.size() == 1
				&& GroupEntry.of(entry) == null && LitebetticaConfig.get().doubleClickLoad
				&& Files.isRegularFile(paths.get(0))) {
			MenuActions.load(press.screen(), paths.get(0));
			return true;
		}
		rowClick(press.browser(), entry, press.ctrl(), press.shift(), true);
		return true;
	}

	/** Called once per rendered frame, on top of everything else on the screen. */
	public static void overlay(Object gui, GuiGraphics graphics, int mouseX, int mouseY) {
		Object browser = Browser.list(gui);
		if (browser == null) {
			return;
		}
		ManagerButtons.sync(gui);
		Chrome.emptyState(graphics, browser);
		Marquee.tick(mouseX, mouseY);
		Marquee.render(graphics);
		ContextMenu.render(graphics, mouseX, mouseY);
	}

	/** Returns true when the key was handled by the manager layer. */
	public static boolean key(Object widget, int keyCode, int scanCode, int modifiers) {
		WidgetFileBrowserBase browser = Browser.list(widget);
		if (browser == null) {
			return false;
		}
		// the key handler is called from the browser widget, the actions need the screen
		Object gui = Browser.owner(widget);
		if (ContextMenu.isOpen() && keyCode == GLFW.GLFW_KEY_ESCAPE) {
			ContextMenu.close();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			boolean had = !Selection.isEmpty() || VersionPanel.current(browser) != null;
			Selection.clear();
			VersionPanel.close(browser);
			return had;
		}

		Minecraft mc = Minecraft.getInstance();
		boolean ctrl = mc.hasControlDown();
		boolean shift = mc.hasShiftDown();

		if (ctrl && shift && keyCode == GLFW.GLFW_KEY_N) {
			MenuActions.newFolder(gui);
			return true;
		}
		if (ctrl && keyCode == GLFW.GLFW_KEY_A) {
			MenuActions.selectAll(gui);
			return true;
		}
		if (ctrl && keyCode == GLFW.GLFW_KEY_C) {
			MenuActions.copy(gui);
			return true;
		}
		if (ctrl && keyCode == GLFW.GLFW_KEY_X) {
			MenuActions.cut(gui);
			return true;
		}
		if (ctrl && keyCode == GLFW.GLFW_KEY_V) {
			MenuActions.paste(gui);
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_DELETE) {
			MenuActions.delete(gui);
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_F2) {
			MenuActions.renameSchematic(gui);
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_F5) {
			MenuActions.refresh(gui);
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
			MenuActions.activate(gui);
			return true;
		}
		return false;
	}

	/** True when the same path was clicked twice in a row, quickly enough to be a double click. */
	public static boolean isDoubleClick(Path path) {
		long now = System.currentTimeMillis();
		boolean doubleClick = path != null && path.equals(lastClickPath) && now - lastClickTime <= DOUBLE_CLICK_MS;
		lastClickPath = path;
		lastClickTime = now;
		return doubleClick;
	}

	/**
	 * The click semantics of Litematica's own rows: plain, Ctrl (toggle), Shift (range).
	 *
	 * @return true when the click was fully handled and Litematica must not act on it any more;
	 *         a plain click returns false so the browser can still navigate into a directory.
	 */
	public static boolean rowClick(Object browser, DirectoryEntry entry, boolean ctrl, boolean shift, boolean navigate) {
		if (entry == null) {
			return false;
		}
		List<Path> paths = Browser.paths(entry);
		if (paths.isEmpty()) {
			return false;
		}
		Path path = paths.get(0);

		GroupEntry group = GroupEntry.of(entry);
		if (group != null && !ctrl && !shift) {
			VersionPanel.toggle(browser, group);
			return true;
		}
		if (ctrl) {
			Selection.toggle(path);
			Selection.setAnchor(path);
			Browser.select(browser, entry);
			return true;
		}
		if (shift && Selection.anchor() != null) {
			List<DirectoryEntry> entries = Browser.entries(browser);
			int to = Selection.indexOf(entries, path);
			int from = Selection.indexOf(entries, Selection.anchor());
			if (from >= 0 && to >= 0) {
				List<Path> range = new ArrayList<>();
				for (int i = Math.min(from, to); i <= Math.max(from, to); i++) {
					for (Path member : Browser.paths(entries.get(i))) {
						if (!range.contains(member)) {
							range.add(member);
						}
					}
				}
				Selection.set(range);
				Browser.select(browser, entry);
				return true;
			}
		}

		Selection.clear();
		Selection.setAnchor(path);
		VersionPanel.close(browser);
		// the release is consumed by this layer, so mirror the click into Litematica's selection:
		// that is what its info panel and its bottom buttons act on
		Browser.select(browser, entry);
		if (navigate && Files.isDirectory(path)) {
			Browser.navigate(browser, path.toFile());
		}
		return false;
	}

	/** True when the entry is part of the addon's own multi selection. */
	public static boolean isSelectedEntry(DirectoryEntry entry) {
		if (entry == null || Selection.isEmpty()) {
			return false;
		}
		for (Path path : Browser.paths(entry)) {
			if (Selection.contains(path)) {
				return true;
			}
		}
		return false;
	}

	/** True when the entry is the browser's own (single) selection, i.e. what the info panel shows. */
	public static boolean isPrimaryEntry(Object browser, DirectoryEntry entry) {
		if (entry == null || !(browser instanceof WidgetFileBrowserBase list)) {
			return false;
		}
		DirectoryEntry last = list.getLastSelectedEntry();
		return last != null && last.getFullPath().equals(entry.getFullPath());
	}

	/** True when the entry is on the clipboard (cut or copied). */
	public static boolean isCutEntry(DirectoryEntry entry) {
		return Clip.isCut() && isClipboardEntry(entry);
	}

	public static boolean isClipboardEntry(DirectoryEntry entry) {
		if (entry == null || Clip.isEmpty()) {
			return false;
		}
		for (Path path : Browser.paths(entry)) {
			if (Clip.contains(path)) {
				return true;
			}
		}
		return false;
	}

	private static void selectRow(WidgetFileBrowserBase browser, Browser.Row row) {
		List<Path> paths = Browser.paths(row.entry());
		boolean allSelected = !paths.isEmpty();
		for (Path path : paths) {
			if (!Selection.contains(path)) {
				allSelected = false;
				break;
			}
		}
		if (allSelected) {
			return;
		}
		Selection.set(paths);
		Selection.setAnchor(paths.get(0));
		Browser.select(browser, row.entry());
	}

	private static List<ContextMenu.Item> rowMenu(Object gui, Browser.Row row) {
		List<Path> rowPaths = Browser.paths(row.entry());
		List<Path> selection = Browser.selectedPaths(gui);
		boolean single = rowPaths.size() == 1;
		Path only = single ? rowPaths.get(0) : null;
		boolean directory = only != null && Files.isDirectory(only);
		boolean loadable = only != null && Files.isRegularFile(only) && FileOps.isSchematic(only);
		boolean inTrash = only != null && Browser.inTrash(only);

		List<ContextMenu.Item> items = new ArrayList<>();
		items.add(loadable
				? ContextMenu.Item.of("加载到内存", () -> MenuActions.load(gui, only))
				: ContextMenu.Item.off("加载到内存"));
		items.add(directory
				? ContextMenu.Item.of("打开文件夹", () -> MenuActions.enter(gui, only))
				: ContextMenu.Item.off("打开文件夹"));
		items.add(ContextMenu.Item.separator());
		items.add(only != null && isLitematic(only)
				? ContextMenu.Item.of("重命名投影名（原版）", () -> MenuActions.renameSchematic(gui))
				: ContextMenu.Item.off("重命名投影名（原版）"));
		items.add(single
				? ContextMenu.Item.of("重命名文件（原版）", () -> MenuActions.renameFile(gui))
				: ContextMenu.Item.off("重命名文件（原版）"));
		items.add(ContextMenu.Item.of("复制" + countSuffix(selection), () -> MenuActions.copy(gui)));
		items.add(ContextMenu.Item.of("剪切" + countSuffix(selection), () -> MenuActions.cut(gui)));
		items.add(ContextMenu.Item.of("原地创建副本", () -> MenuActions.duplicate(gui)));
		items.add(ContextMenu.Item.of(pasteLabel(), !Clip.isEmpty(), () -> MenuActions.paste(gui)));
		items.add(ContextMenu.Item.separator());
		if (inTrash) {
			items.add(ContextMenu.Item.of("从回收站还原", () -> MenuActions.restoreFromTrash(gui)));
		} else {
			items.add(ContextMenu.Item.of("删除（原版确认）", () -> MenuActions.delete(gui)));
			items.add(ContextMenu.Item.of("移到回收站", () -> MenuActions.moveToTrash(gui)));
		}
		items.add(ContextMenu.Item.separator());
		items.add(ContextMenu.Item.of("复制完整路径", () -> MenuActions.copyPath(gui)));
		items.add(ContextMenu.Item.of("在资源管理器中打开", () -> MenuActions.openInExplorer(gui)));
		return items;
	}

	private static List<ContextMenu.Item> backgroundMenu(Object gui) {
		List<ContextMenu.Item> items = new ArrayList<>();
		items.add(ContextMenu.Item.of("新建文件夹", () -> MenuActions.newFolder(gui)));
		items.add(ContextMenu.Item.of(pasteLabel(), !Clip.isEmpty(), () -> MenuActions.paste(gui)));
		items.add(ContextMenu.Item.separator());
		items.add(ContextMenu.Item.of("全选", () -> MenuActions.selectAll(gui)));
		items.add(ContextMenu.Item.of("刷新", () -> MenuActions.refresh(gui)));
		items.add(ContextMenu.Item.of("排序：" + LitebetticaConfig.get().sort.label(), () -> MenuActions.cycleSort(gui)));
		items.add(ContextMenu.Item.separator());
		items.add(ContextMenu.Item.of("回收站", () -> MenuActions.openTrash(gui)));
		boolean inTrash = Browser.inTrash(Browser.currentDir(gui).toPath());
		items.add(ContextMenu.Item.of("清空回收站", inTrash, () -> MenuActions.emptyTrash(gui)));
		items.add(ContextMenu.Item.of("在资源管理器中打开", () -> MenuActions.openInExplorer(gui)));
		return items;
	}

	/** The paste item doubles as the clipboard indicator when no marked row is on screen. */
	private static String pasteLabel() {
		return Clip.isEmpty() ? "粘贴" : "粘贴（剪贴板 " + Clip.paths().size() + " 项）";
	}

	private static String countSuffix(List<Path> paths) {
		return paths.size() > 1 ? " " + paths.size() + " 项" : "";
	}

	private static boolean isLitematic(Path path) {
		return path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".litematic");
	}
}
