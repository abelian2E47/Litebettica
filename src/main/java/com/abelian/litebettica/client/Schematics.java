package com.abelian.litebettica.client;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;

import com.abelian.litebettica.client.fs.SortMode;

/** Sorting and version grouping applied to Litematica's own browser entries. */
public final class Schematics {
	private Schematics() {
	}

	/** Shared prefix of names that only differ by a trailing version number, or null. */
	private static String groupKey(String base) {
		int end = base.length();
		int i = end;
		while (i > 0 && Character.isDigit(base.charAt(i - 1))) {
			i--;
		}
		if (i == end) {
			return null;
		}
		int start = i;
		while (start > 0) {
			char c = base.charAt(start - 1);
			if (c == ' ' || c == '_' || c == '-' || c == 'v' || c == 'V') {
				start--;
			} else {
				break;
			}
		}
		return start == 0 ? null : base.substring(0, start);
	}

	private static String baseName(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}

	/** Re-orders Litematica's freshly built entry list and collapses version groups. */
	public static void organise(List<DirectoryEntry> entries, SortMode mode) {
		if (entries.isEmpty()) {
			return;
		}
		Map<String, List<DirectoryEntry>> groups = new LinkedHashMap<>();
		for (DirectoryEntry entry : new ArrayList<>(entries)) {
			if (entry.getType() != DirectoryEntryType.FILE) {
				continue;
			}
			String key = groupKey(baseName(entry.getName()));
			if (key != null) {
				groups.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
			}
		}

		List<DirectoryEntry> result = new ArrayList<>(entries.size());
		List<String> emitted = new ArrayList<>();
		for (DirectoryEntry entry : new ArrayList<>(entries)) {
			if (entry.getType() == DirectoryEntryType.FILE) {
				String key = groupKey(baseName(entry.getName()));
				if (key != null && groups.get(key).size() > 1) {
					if (!emitted.contains(key)) {
						emitted.add(key);
						List<File> files = new ArrayList<>();
						for (DirectoryEntry member : groups.get(key)) {
							files.add(member.getFullPath().toFile());
						}
						files.sort(Comparator.comparingInt(file -> versionOf(file.getName())));
						result.add(new GroupEntry(DirectoryEntryType.FILE, entry.getDirectory(), key, files));
					}
					continue;
				}
			}
			result.add(entry);
		}
		result.sort((a, b) -> {
			boolean dirA = a.getType() == DirectoryEntryType.DIRECTORY;
			boolean dirB = b.getType() == DirectoryEntryType.DIRECTORY;
			if (dirA != dirB) {
				return dirA ? -1 : 1;
			}
			String nameA = a.getName().toLowerCase();
			String nameB = b.getName().toLowerCase();
			return switch (mode) {
				case NAME -> naturalCompare(nameA, nameB);
				case TIME_ASC -> Long.compare(modified(a), modified(b));
				case SIZE_DESC -> Long.compare(length(b), length(a));
				case TIME_DESC -> Long.compare(modified(b), modified(a));
			};
		});
		entries.clear();
		entries.addAll(result);
	}

	private static long modified(DirectoryEntry entry) {
		return entry.getFullPath().toFile().lastModified();
	}

	private static long length(DirectoryEntry entry) {
		File file = entry.getFullPath().toFile();
		return file.isDirectory() ? 0L : file.length();
	}

	/** Trailing version number of a file name, as a plain int (0 when there is none). */
	private static int versionOf(String fileName) {
		String base = baseName(fileName);
		int i = base.length();
		while (i > 0 && Character.isDigit(base.charAt(i - 1))) {
			i--;
		}
		try {
			return i == base.length() ? 0 : Integer.parseInt(base.substring(i));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/**
	 * Name order that treats digit runs as numbers, so v9 comes before v10 and 0.21 before 1.21
	 * instead of the other way round like a plain string compare would do it.
	 */
	static int naturalCompare(String a, String b) {
		int i = 0;
		int j = 0;
		while (i < a.length() && j < b.length()) {
			char ca = a.charAt(i);
			char cb = b.charAt(j);
			if (Character.isDigit(ca) && Character.isDigit(cb)) {
				int startA = i;
				int startB = j;
				while (i < a.length() && Character.isDigit(a.charAt(i))) {
					i++;
				}
				while (j < b.length() && Character.isDigit(b.charAt(j))) {
					j++;
				}
				String numA = a.substring(startA, i);
				String numB = b.substring(startB, j);
				if (numA.length() != numB.length()) {
					return numA.length() - numB.length();
				}
				int cmp = numA.compareTo(numB);
				if (cmp != 0) {
					return cmp;
				}
			} else {
				int cmp = Character.compare(Character.toLowerCase(ca), Character.toLowerCase(cb));
				if (cmp != 0) {
					return cmp;
				}
				i++;
				j++;
			}
		}
		return (a.length() - i) - (b.length() - j);
	}
}
