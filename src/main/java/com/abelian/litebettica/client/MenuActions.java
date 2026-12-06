package com.abelian.litebettica.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.abelian.litebettica.client.api.Litematica;
import com.abelian.litebettica.client.fs.FileOps;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiConfirmAction;
import fi.dy.masa.malilib.gui.GuiTextInputFeedback;
import fi.dy.masa.malilib.gui.Message.MessageType;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.interfaces.IConfirmationListener;
import fi.dy.masa.malilib.interfaces.IStringConsumerFeedback;

import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * All file commands of the manager, shared by the toolbar, the context menu, the keyboard
 * shortcuts and the double click handling.
 *
 * <p>Rename and delete deliberately go through Litematica's own machinery: the rename dialog is
 * the same {@code GuiTextInputFeedback} with the same translation key and the same
 * {@code SchematicMetadata} rewrite Litematica uses, and the delete confirmation is Litematica's
 * own {@link GuiConfirmAction} with its translation keys.
 */
public final class MenuActions {
	private MenuActions() {
	}

	public static void load(Object gui, Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			Browser.message(gui, MessageType.ERROR, "请选择一个投影文件");
			return;
		}
		if (Litematica.load(path)) {
			Browser.message(gui, MessageType.SUCCESS, "已加载 " + path.getFileName());
		} else {
			Browser.message(gui, MessageType.ERROR, "加载失败：" + path.getFileName());
		}
	}

	public static void enter(Object gui, Path path) {
		if (path == null || !Files.isDirectory(path)) {
			Browser.message(gui, MessageType.ERROR, "请选择一个文件夹");
			return;
		}
		Browser.navigate(gui, path.toFile());
	}

	/** Enter key / double click: open a folder, load a schematic. */
	public static void activate(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.size() != 1) {
			Browser.message(gui, MessageType.ERROR, "请先选中一项");
			return;
		}
		Path path = paths.get(0);
		if (Files.isDirectory(path)) {
			enter(gui, path);
		} else {
			load(gui, path);
		}
	}

	/** Litematica's own schematic rename: rewrites the metadata name inside the .litematic file. */
	public static void renameSchematic(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.size() != 1) {
			Browser.message(gui, MessageType.ERROR,
					paths.isEmpty() ? "请先选中要重命名的投影" : "一次只能重命名一项");
			return;
		}
		Path path = paths.get(0);
		if (!Files.isRegularFile(path) || !isLitematic(path)) {
			renameFile(gui);
			return;
		}
		Litematica.Meta meta = Litematica.meta(path);
		String current = meta != null && meta.name() != null && !meta.name().isBlank()
				? meta.name()
				: baseName(path);
		GuiBase.openGui(new GuiTextInputFeedback(256, "litematica.gui.title.rename_schematic", current,
				asScreen(gui), new SchematicRename(gui, path)));
	}

	/** Renames the file (or folder) itself on disk. */
	public static void renameFile(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.size() != 1) {
			Browser.message(gui, MessageType.ERROR,
					paths.isEmpty() ? "请先选中要重命名的项目" : "一次只能重命名一项");
			return;
		}
		Path path = paths.get(0);
		String current = path.getFileName().toString();
		GuiBase.openGui(new GuiTextInputFeedback(256, "重命名文件", current, asScreen(gui), value -> {
			String name = FileOps.safeName(value);
			if (name.equals(current)) {
				return true;
			}
			if (Files.exists(path.resolveSibling(name))) {
				Browser.message(gui, MessageType.ERROR, "同名项目已存在：" + name);
				return false;
			}
			if (FileOps.move(path, path.resolveSibling(name))) {
				Selection.clear();
				Browser.refresh(gui);
				return true;
			}
			Browser.message(gui, MessageType.ERROR, "重命名失败：" + current);
			return false;
		}));
	}

	public static void copy(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要复制的内容");
			return;
		}
		Clip.set(paths, false);
	}

	public static void cut(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要剪切的内容");
			return;
		}
		Clip.set(paths, true);
	}

	public static void paste(Object gui) {
		if (Clip.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "剪贴板为空");
			return;
		}
		Path target = Browser.currentDir(gui).toPath();
		Path absoluteTarget = target.toAbsolutePath().normalize();
		boolean cut = Clip.isCut();
		for (Path source : new ArrayList<>(Clip.paths())) {
			if (!Files.exists(source)) {
				continue;
			}
			Path absoluteSource = source.toAbsolutePath().normalize();
			if (absoluteSource.equals(absoluteTarget)) {
				Browser.message(gui, MessageType.ERROR, "不能把文件夹粘贴到它自己里面");
				continue;
			}
			Path dest = FileOps.unique(target, source.getFileName().toString());
			if (dest.toAbsolutePath().normalize().startsWith(absoluteSource)) {
				Browser.message(gui, MessageType.ERROR, "不能把文件夹粘贴到它自己里面");
				continue;
			}
			if (cut) {
				FileOps.move(source, dest);
			} else {
				FileOps.copy(source, target);
			}
		}
		if (cut) {
			Clip.clear();
		}
		Selection.clear();
		Browser.refresh(gui);
	}

	/** Delete, confirmed with Litematica's own dialog; the target depends on the config. */
	/** Copies the selection next to itself ("name (2)"), like Explorer's Ctrl+drag duplicate. */
	public static void duplicate(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要复制的项目");
			return;
		}
		for (Path source : paths) {
			Path parent = source.getParent();
			if (parent != null && Files.exists(source)) {
				FileOps.copy(source, parent);
			}
		}
		Browser.refresh(gui);
	}

	public static void delete(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要删除的项目");
			return;
		}
		String label = paths.size() == 1
				? paths.get(0).getFileName().toString()
				: paths.size() + " 个项目";
		Screen parent = asScreen(gui);
		GuiBase.openGui(new GuiConfirmAction(400, "litematica.gui.title.confirm_file_deletion",
				new ConfirmDelete(parent, paths), parent,
				"litematica.gui.message.confirm_file_deletion", new Object[] { label }));
	}

	public static void moveToTrash(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要删除的项目");
			return;
		}
		Path root = Litematica.schematicsDir().toPath();
		Path trash = root.resolve(FileOps.TRASH);
		int done = 0;
		for (Path path : paths) {
			Path dest = FileOps.trashPath(path, root, trash);
			if (dest != null && FileOps.move(path, dest)) {
				done++;
			}
		}
		Selection.clear();
		Browser.refresh(gui);
		Browser.message(gui, MessageType.SUCCESS, "已移到回收站 " + done + " 项");
	}

	public static void restoreFromTrash(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中要还原的项目");
			return;
		}
		Path root = Litematica.schematicsDir().toPath();
		Path trash = root.resolve(FileOps.TRASH);
		int done = 0;
		for (Path path : paths) {
			if (FileOps.restore(path, root, trash)) {
				done++;
			}
		}
		Selection.clear();
		Browser.refresh(gui);
		Browser.message(gui, done > 0 ? MessageType.SUCCESS : MessageType.ERROR, "已还原 " + done + " 项");
	}

	public static void openTrash(Object gui) {
		Path trash = Litematica.schematicsDir().toPath().resolve(FileOps.TRASH);
		try {
			Files.createDirectories(trash);
		} catch (Exception ignored) {
		}
		int purged = FileOps.purgeTrash(trash, LitebetticaConfig.get().trashKeepDays);
		Browser.navigate(gui, trash.toFile());
		if (purged > 0) {
			Browser.message(gui, MessageType.SUCCESS,
					"已清理 " + purged + " 个超过 " + LitebetticaConfig.get().trashKeepDays + " 天的回收站项目");
		}
	}

	/** Permanently removes everything in the recycle bin, behind a confirmation dialog. */
	public static void emptyTrash(Object gui) {
		Path trash = Litematica.schematicsDir().toPath().resolve(FileOps.TRASH);
		Screen parent = asScreen(gui);
		GuiBase.openGui(new GuiConfirmAction(400, "清空回收站", new ConfirmEmptyTrash(gui, trash), parent,
				"确定要永久删除回收站里的所有内容吗？此操作无法撤销。", new Object[0]));
	}

	public static void newFolder(Object gui) {
		GuiBase.openGui(new GuiTextInputFeedback(256, "新建文件夹", "新建文件夹", asScreen(gui), value -> {
			String name = FileOps.safeName(value);
			Path dir = Browser.currentDir(gui).toPath().resolve(name);
			try {
				if (Files.exists(dir)) {
					Browser.message(gui, MessageType.ERROR, "同名项目已存在：" + name);
					return false;
				}
				Files.createDirectories(dir);
				Browser.refresh(gui);
				return true;
			} catch (Exception e) {
				Browser.message(gui, MessageType.ERROR, "创建失败：" + e.getMessage());
				return false;
			}
		}));
	}

	public static void selectAll(Object gui) {
		Object browser = Browser.list(gui);
		List<Path> paths = new ArrayList<>();
		for (DirectoryEntry entry : Browser.entries(browser)) {
			for (Path path : Browser.paths(entry)) {
				if (!paths.contains(path)) {
					paths.add(path);
				}
			}
		}
		Selection.set(paths);
		if (!paths.isEmpty()) {
			Selection.setAnchor(paths.get(0));
		}
	}

	public static void refresh(Object gui) {
		Browser.refresh(gui);
	}

	public static void cycleSort(Object gui) {
		LitebetticaConfig.get().sort = LitebetticaConfig.get().sort.next();
		LitebetticaConfig.save();
		ManagerButtons.refreshSortLabel();
		Browser.refresh(gui);
	}


	public static void copyPath(Object gui) {
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.isEmpty()) {
			Browser.message(gui, MessageType.ERROR, "请先选中项目");
			return;
		}
		StringBuilder text = new StringBuilder();
		for (Path path : paths) {
			if (text.length() > 0) {
				text.append(System.lineSeparator());
			}
			text.append(path.toAbsolutePath());
		}
		Minecraft.getInstance().keyboardHandler.setClipboard(text.toString());
		Browser.message(gui, MessageType.SUCCESS, "已复制 " + paths.size() + " 条路径");
	}

	public static void openInExplorer(Object gui) {
		Path target = Browser.currentDir(gui).toPath();
		List<Path> paths = Browser.selectedPaths(gui);
		if (paths.size() == 1) {
			Path path = paths.get(0);
			target = Files.isDirectory(path) ? path : path.getParent();
		}
		if (target == null) {
			Browser.message(gui, MessageType.ERROR, "无法定位文件夹");
			return;
		}
		try {
			Util.getPlatform().openPath(target);
		} catch (Throwable t) {
			Browser.message(gui, MessageType.ERROR, "打开失败：" + t);
		}
	}

	private static Screen asScreen(Object gui) {
		return gui instanceof Screen screen ? screen : null;
	}

	private static boolean isLitematic(Path path) {
		String name = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
		return name.endsWith(".litematic");
	}

	private static String baseName(Path path) {
		String name = path.getFileName().toString();
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}

	/** The rename consumer from Litematica's schematic manager, against our own screen. */
	private record SchematicRename(Object gui, Path path) implements IStringConsumerFeedback {
		@Override
		public boolean setString(String value) {
			String name = value == null ? "" : value.trim();
			if (name.isEmpty()) {
				return false;
			}
			if (Litematica.renameMetadata(this.path(), name)) {
				Browser.clearMetadataCache(this.gui());
				Browser.refresh(this.gui());
				Browser.message(this.gui(), MessageType.SUCCESS, "已重命名为 " + name);
				return true;
			}
			Browser.message(this.gui(), MessageType.ERROR, "重命名失败，文件可能已损坏或被占用");
			return false;
		}
	}

	/** Confirmation listener that wipes the whole recycle bin. */
	private record ConfirmEmptyTrash(Object gui, Path trash) implements IConfirmationListener {
		@Override
		public boolean onActionConfirmed() {
			int removed = FileOps.emptyTrash(this.trash());
			Selection.clear();
			Browser.refresh(this.gui());
			Browser.message(this.gui(), MessageType.SUCCESS, "已永久删除 " + removed + " 项");
			return true;
		}

		@Override
		public boolean onActionCancelled() {
			return true;
		}
	}

	/** The confirmation listener from Litematica's file deleter, applied to the whole selection. */
	private static final class ConfirmDelete implements IConfirmationListener {
		private final Screen parent;
		private final List<Path> paths;

		private ConfirmDelete(Screen parent, List<Path> paths) {
			this.parent = parent;
			this.paths = paths;
		}

		@Override
		public boolean onActionConfirmed() {
			Path root = Litematica.schematicsDir().toPath();
			Path trash = root.resolve(FileOps.TRASH);
			boolean useTrash = LitebetticaConfig.get().deleteToTrash;
			int done = 0;
			for (Path path : this.paths) {
				if (!Files.exists(path)) {
					continue;
				}
				// nothing inside the recycle bin can be moved into it again: purge it for real
				if (!useTrash || Browser.inTrash(path)) {
					if (FileOps.deleteTree(path) > 0) {
						done++;
					}
					continue;
				}
				Path dest = FileOps.trashPath(path, root, trash);
				if (dest != null && FileOps.move(path, dest)) {
					done++;
				}
			}
			Selection.clear();
			Browser.refresh(this.parent);
			Browser.message(this.parent, MessageType.SUCCESS,
					(useTrash ? "已移到回收站 " : "已删除 ") + done + " 项");
			return true;
		}

		@Override
		public boolean onActionCancelled() {
			return true;
		}
	}
}
