package com.abelian.litebettica.client;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;

/**
 * A collapsed row for schematic files that only differ by their trailing version number.
 *
 * <p>MaLiLib 0.27 turned {@code DirectoryEntry} into a final record, so a group can no longer be
 * a subclass of it. The row therefore stays a real entry that points at one actual file - which
 * is what Litematica's own buttons resolve - and everything that makes it a group lives here,
 * keyed by that entry: the shared prefix, the member files, and the member the row currently
 * stands for. Re-pointing the row at another version swaps the entry, which the caller has to put
 * back into the list.
 */
public final class GroupEntry {
	private static final Map<DirectoryEntry, GroupEntry> ROWS = new WeakHashMap<>();

	private final Path directory;
	private final String prefix;
	private final List<File> members;
	private DirectoryEntry row;

	public GroupEntry(Path directory, String prefix, List<File> members) {
		this.directory = directory;
		this.prefix = prefix;
		this.members = members;
		File newest = members.isEmpty() ? null : members.get(members.size() - 1);
		this.row = entryFor(newest == null ? prefix : newest.getName());
		ROWS.put(this.row, this);
	}

	/** The entry of another member of the same group, e.g. the version the user picked. */
	private DirectoryEntry entryFor(String fileName) {
		return new DirectoryEntry(DirectoryEntryType.FILE, this.directory, fileName, "[" + this.members.size() + "] ");
	}

	/** The group a row stands for, or null when the row is a plain file or folder. */
	public static GroupEntry of(DirectoryEntry entry) {
		return entry == null ? null : ROWS.get(entry);
	}

	public List<File> members() {
		return this.members;
	}

	/** The entry that is currently in the list for this group. */
	public DirectoryEntry row() {
		return this.row;
	}

	public String prefix() {
		return this.prefix;
	}

	/**
	 * Makes the row stand for {@code file} and returns the new entry. The old entry stops being a
	 * group row, the caller has to replace it in the list.
	 */
	public DirectoryEntry select(File file) {
		if (file == null || !this.members.contains(file)) {
			return this.row;
		}
		if (file.getName().equals(this.row.getName())) {
			return this.row;
		}
		ROWS.remove(this.row);
		this.row = entryFor(file.getName());
		ROWS.put(this.row, this);
		return this.row;
	}
}
