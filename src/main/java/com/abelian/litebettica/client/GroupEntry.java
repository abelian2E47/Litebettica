package com.abelian.litebettica.client;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;

/**
 * A collapsed row for schematic files that only differ by their trailing version number.
 *
 * <p>{@code getName()} stays the real file name of the newest version so Litematica's own
 * buttons still resolve a file, only the displayed text is the shared prefix plus a count.
 */
public class GroupEntry extends DirectoryEntry {
	private final String prefix;
	private final List<File> members;
	private File selectedFile;

	public GroupEntry(DirectoryEntryType type, Path directory, String prefix, List<File> members) {
		super(type, directory, members.isEmpty() ? prefix : members.get(members.size() - 1).getName(), "");
		this.prefix = prefix;
		this.members = members;
		this.selectedFile = members.isEmpty() ? directory.resolve(prefix).toFile() : members.get(members.size() - 1);
	}

	public List<File> members() {
		return this.members;
	}

	public void select(File file) {
		if (this.members.contains(file)) {
			this.selectedFile = file;
		}
	}

	@Override
	public Path getFullPath() {
		return this.selectedFile.toPath();
	}

	@Override
	public String getDisplayName() {
		return this.prefix + " [" + this.members.size() + "]";
	}
}
