package com.abelian.litebettica.client;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.abelian.litebettica.mixin.WidgetListBaseAccessor;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;

/**
 * Ctrl+click / Shift+click selection, layered on top of Litematica's single selection.
 * Litematica itself keeps its normal "last selected entry" and shows it in the info panel.
 */
public final class Selection {
	private static final Set<Path> PATHS = new LinkedHashSet<>();
	private static Path anchor;

	private Selection() {
	}

	public static void toggle(Path path) {
		if (!PATHS.remove(path)) {
			PATHS.add(path);
		}
	}

	public static void set(List<Path> paths) {
		PATHS.clear();
		PATHS.addAll(paths);
	}

	public static void clear() {
		PATHS.clear();
	}

	public static boolean contains(Path path) {
		return PATHS.contains(path);
	}

	public static boolean isEmpty() {
		return PATHS.isEmpty();
	}

	public static List<Path> paths() {
		return new ArrayList<>(PATHS);
	}

	public static Path anchor() {
		return anchor;
	}

	public static void setAnchor(Path path) {
		anchor = path;
	}

	/** All entries the browser currently shows (in display order). */
	@SuppressWarnings("unchecked")
	public static List<DirectoryEntry> contents(Object browser) {
		try {
			return (List<DirectoryEntry>) (List<?>) ((WidgetListBaseAccessor) browser).litebettica$listContents();
		} catch (Throwable t) {
			return List.of();
		}
	}

	public static int indexOf(List<DirectoryEntry> entries, Path path) {
		for (int i = 0; i < entries.size(); i++) {
			if (entries.get(i).getFullPath().toPath().equals(path)) {
				return i;
			}
		}
		return -1;
	}

	/** Makes {@code entry} Litematica's own selection, so its info panel and buttons follow. */
	public static void select(Object browser, DirectoryEntry entry) {
		List<DirectoryEntry> entries = contents(browser);
		int index = indexOf(entries, entry.getFullPath().toPath());
		for (Class<?> type = browser.getClass(); type != null; type = type.getSuperclass()) {
			try {
				java.lang.reflect.Method set = type.getDeclaredMethod("setLastSelectedEntry", Object.class, int.class);
				set.setAccessible(true);
				set.invoke(browser, entry, index);
				return;
			} catch (NoSuchMethodException ignored) {
			} catch (Throwable ignored) {
				return;
			}
		}
	}
}
