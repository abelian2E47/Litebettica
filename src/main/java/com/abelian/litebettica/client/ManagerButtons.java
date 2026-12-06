package com.abelian.litebettica.client;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

import com.abelian.litebettica.mixin.WidgetListBaseAccessor;

import fi.dy.masa.litematica.gui.GuiSchematicLoad;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;

/**
 * The manager tool row: stock MaLiLib buttons, in one row under Litematica's own title, grouped by
 * what they do. This class owns positions and enabled states only - the buttons are plain
 * {@link ButtonGeneric} widgets, exactly like the ones Litematica puts at the bottom.
 *
 * <p>Litematica clears and rebuilds its own button list on a selection change (0.21+) or leaves
 * it alone (0.19), so the row re-attaches itself from {@link #sync(Object)} as soon as the
 * screen's list no longer holds it; that runs once per frame and only re-reads the selection
 * when it actually changed.
 */
public final class ManagerButtons {
	private static final int Y = Chrome.TOOLBAR_Y + 2;
	private static final int HEIGHT = 16;
	private static final int PAD_X = 6;
	private static final int GAP = 2;
	private static final int GROUP = 9;

	private static final List<ButtonGeneric> BUTTONS = new ArrayList<>();
	private static ButtonGeneric sortButton;
	private static ButtonGeneric infoButton;
	private static Object owner;
	private static int selectionCount;
	private static boolean singleSchematic;
	private static String lastSortLabel = "";
	private static long lastScan;
	private static Field buttonsField;

	private ManagerButtons() {
	}

	private record Action(String label, String hover, BooleanSupplier enabled, Runnable run) {
	}

	public static void addTo(GuiSchematicLoad gui) {
		WidgetFileBrowserBase list = Browser.list(gui);
		if (list instanceof WidgetListBaseAccessor accessor) {
			// single click stays a selection; Ctrl+click and the rubber band are our own layer
			accessor.litebettica$allowMultiSelection(false);
		}

		owner = gui;
		BUTTONS.clear();
		sortButton = null;
		infoButton = null;

		List<Action> actions = new ArrayList<>();
		actions.add(new Action("新建", "新建文件夹", () -> true, () -> MenuActions.newFolder(gui)));
		actions.add(new Action("改名", "重命名所选投影（使用投影自带的重命名）",
				() -> singleSchematic, () -> MenuActions.renameSchematic(gui)));
		actions.add(new Action("复制", "复制所选", () -> selectionCount > 0, () -> MenuActions.copy(gui)));
		actions.add(new Action("剪切", "剪切所选", () -> selectionCount > 0, () -> MenuActions.cut(gui)));
		actions.add(new Action("粘贴", "粘贴到当前文件夹", () -> !Clip.isEmpty(), () -> MenuActions.paste(gui)));
		actions.add(new Action("删除", "删除所选（使用投影自带的确认对话框）", () -> selectionCount > 0,
				() -> MenuActions.delete(gui)));
		actions.add(new Action("回收", "打开回收站", () -> true, () -> MenuActions.openTrash(gui)));
		actions.add(new Action("排序:" + LitebetticaConfig.get().sort.shortLabel(), "切换排序方式", () -> true,
				() -> MenuActions.cycleSort(gui)));

		int x = 12;
		for (int i = 0; i < actions.size(); i++) {
			if (i == 2 || i == 5) {
				x += GROUP - GAP;
			}
			Action action = actions.get(i);
			int width = gui.getStringWidth(action.label()) + PAD_X;
			ButtonGeneric button = new ButtonGeneric(x, Y, width, HEIGHT, action.label());
			button.setHoverStrings(action.hover());
			button.setEnabled(action.enabled().getAsBoolean());
			gui.addButton(button, (base, mouseButton) -> action.run().run());
			if (action.label().startsWith("排序")) {
				sortButton = button;
			}
			BUTTONS.add(button);
			x += width + GAP;
		}
		lastSortLabel = sortLabelText();

		// the info strip on/off switch, right aligned on the same row
		int width = gui.getStringWidth(infoLabel()) + PAD_X;
		infoButton = new ButtonGeneric(gui.getScreenWidth() - 12 - width, Y, width, HEIGHT, infoLabel());
		infoButton.setHoverStrings("信息窗显示：简 / 繁");
		gui.addButton(infoButton, (base, mouseButton) -> toggleInfo(gui));

		lastScan = 0L;
		selectionCount = 0;
		singleSchematic = false;
	}

	/** Flips the info strip between the one line summary and Litematica's full fields. */
	private static void toggleInfo(GuiSchematicLoad gui) {
		InfoWindow.toggle();
		Object browser = Browser.list(gui);
		if (browser != null) {
			Browser.relayout(browser, Browser.bounds(browser).totalWidth(), InfoWindow.listHeight(gui.getScreenHeight()));
		}
		refreshInfoLabel();
	}

	private static String infoLabel() {
		return "信息:" + (LitebetticaConfig.get().infoDetailed ? "繁" : "简");
	}

	private static String sortLabelText() {
		return "排序:" + LitebetticaConfig.get().sort.shortLabel();
	}

	/** Keeps labels and enabled states honest; cheap enough to run once per frame. */
	public static void sync(Object gui) {
		if (gui != owner) {
			return;
		}
		if (BUTTONS.isEmpty() || !attached(gui)) {
			// Litematica dropped its buttons (selection change on 0.21+, or an outright clear)
			addTo((GuiSchematicLoad) gui);
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastScan > 100L) {
			// reading the selection touches the file system, a few times a second is plenty
			lastScan = now;
			List<Path> paths = Browser.selectedPaths(gui);
			selectionCount = paths.size();
			singleSchematic = paths.size() == 1
					&& Files.isRegularFile(paths.get(0))
					&& paths.get(0).getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".litematic");
		}

		int index = 0;
		for (ButtonGeneric button : BUTTONS) {
			index++;
			button.setEnabled(enabledState(index));
		}
		if (sortButton != null) {
			refreshSortLabel();
		}
	}

	/**
	 * True while every button of the tool row is still in the screen's own button list. A field
	 * that cannot be read counts as attached, so nothing is ever added twice.
	 */
	private static boolean attached(Object gui) {
		if (!(gui instanceof GuiBase base)) {
			return true;
		}
		try {
			Field field = buttonsField;
			if (field == null) {
				field = GuiBase.class.getDeclaredField("buttons");
				field.setAccessible(true);
				buttonsField = field;
			}
			if (!(field.get(base) instanceof List<?> list)) {
				return true;
			}
			for (ButtonGeneric button : BUTTONS) {
				if (!list.contains(button)) {
					return false;
				}
			}
			return true;
		} catch (Throwable t) {
			return true;
		}
	}

	/** Same indices as the action list above. */
	private static boolean enabledState(int index) {
		return switch (index) {
			case 2 -> singleSchematic;
			case 3, 4, 6 -> selectionCount > 0;
			case 5 -> !Clip.isEmpty();
			default -> true;
		};
	}

	/** Keeps the toolbar label in sync when the sort order changes from the context menu. */
	public static void refreshSortLabel() {
		if (sortButton == null) {
			return;
		}
		String label = sortLabelText();
		if (!label.equals(lastSortLabel)) {
			lastSortLabel = label;
			sortButton.setDisplayString(label);
		}
	}

	public static void refreshInfoLabel() {
		if (infoButton != null) {
			infoButton.setDisplayString(infoLabel());
		}
	}

}
