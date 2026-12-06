package com.abelian.litebettica.client.fs;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

import com.abelian.litebettica.Litebettica;

/** All schematic file operations used by the manager screen. */
public final class FileOps {
	public static final Set<String> SCHEMATIC_EXTENSIONS = Set.of("litematic", "schematic", "schem", "nbt");
	public static final String TRASH = ".trash";

	private FileOps() {
	}

	public static boolean isSchematic(Path path) {
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		int dot = name.lastIndexOf('.');
		return dot > 0 && SCHEMATIC_EXTENSIONS.contains(name.substring(dot + 1));
	}

	/** Collision free destination inside {@code dir}. */
	public static Path unique(Path dir, String name) {
		Path target = dir.resolve(name);
		if (!Files.exists(target)) {
			return target;
		}
		String base = name;
		String ext = "";
		int dot = name.lastIndexOf('.');
		if (dot > 0) {
			base = name.substring(0, dot);
			ext = name.substring(dot);
		}
		for (int i = 2; i < 1000; i++) {
			Path candidate = dir.resolve(base + " (" + i + ")" + ext);
			if (!Files.exists(candidate)) {
				return candidate;
			}
		}
		return dir.resolve(base + "-" + System.currentTimeMillis() + ext);
	}

	public static boolean copy(Path src, Path dstDir) {
		try {
			Path dst = unique(dstDir, src.getFileName().toString());
			copyTree(src, dst);
			return true;
		} catch (IOException e) {
			Litebettica.LOGGER.warn("Copy failed: {}", src, e);
			return false;
		}
	}

	public static void copyTree(Path src, Path dst) throws IOException {
		if (Files.isDirectory(src)) {
			Files.createDirectories(dst);
			try (DirectoryStream<Path> stream = Files.newDirectoryStream(src)) {
				for (Path child : stream) {
					copyTree(child, dst.resolve(child.getFileName().toString()));
				}
			}
		} else {
			Path parent = dst.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	public static boolean move(Path src, Path dst) {
		try {
			Path parent = dst.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
			return true;
		} catch (IOException e) {
			Litebettica.LOGGER.warn("Move failed: {} -> {}", src, dst, e);
			return false;
		}
	}

	public static Path trashPath(Path item, Path root, Path trashRoot) {
		Path abs = item.toAbsolutePath().normalize();
		Path base = root.toAbsolutePath().normalize();
		if (!abs.startsWith(base) || abs.equals(base)) {
			return null;
		}
		Path rel = base.relativize(abs);
		if (rel.getNameCount() > 0 && rel.getName(0).toString().equals(TRASH)) {
			return null;
		}
		String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS").format(new Date());
		Path stampDir = trashRoot.resolve(stamp);
		for (int i = 2; Files.exists(stampDir); i++) {
			stampDir = trashRoot.resolve(stamp + "-" + i);
		}
		return stampDir.resolve(rel);
	}

	/** Restores a trashed entry back to its original relative location. */
	public static boolean restore(Path item, Path root, Path trashRoot) {
		Path base = root.toAbsolutePath().normalize();
		Path trash = trashRoot.toAbsolutePath().normalize();
		Path abs = item.toAbsolutePath().normalize();
		if (!abs.startsWith(trash) || abs.equals(trash)) {
			return false;
		}
		Path rel = trash.relativize(abs);
		if (rel.getNameCount() <= 1) {
			boolean any = false;
			try (DirectoryStream<Path> stream = Files.newDirectoryStream(abs)) {
				for (Path child : stream) {
					any |= restoreTo(child, base.resolve(child.getFileName().toString()));
				}
			} catch (IOException e) {
				return false;
			}
			return any;
		}
		Path wanted = base.resolve(rel.subpath(1, rel.getNameCount()));
		return restoreTo(abs, wanted);
	}

	private static boolean restoreTo(Path item, Path wanted) {
		Path dst = wanted;
		if (Files.exists(dst)) {
			dst = unique(wanted.getParent(), wanted.getFileName().toString());
		}
		return move(item, dst);
	}

	public static int purgeTrash(Path trashRoot, int keepDays) {
		if (keepDays <= 0 || !Files.isDirectory(trashRoot)) {
			return 0;
		}
		long cut = System.currentTimeMillis() - keepDays * 86_400_000L;
		int removed = 0;
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(trashRoot)) {
			for (Path stamp : stream) {
				if (lastModified(stamp) < cut) {
					removed += deleteTree(stamp);
				}
			}
		} catch (IOException ignored) {
		}
		return removed;
	}

	public static int emptyTrash(Path trashRoot) {
		int removed = 0;
		if (!Files.isDirectory(trashRoot)) {
			return 0;
		}
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(trashRoot)) {
			for (Path child : stream) {
				removed += deleteTree(child);
			}
		} catch (IOException ignored) {
		}
		return removed;
	}

	public static int deleteTree(Path item) {
		try {
			if (Files.isDirectory(item)) {
				try (DirectoryStream<Path> stream = Files.newDirectoryStream(item)) {
					for (Path child : stream) {
						deleteTree(child);
					}
				}
			}
			Files.deleteIfExists(item);
			return 1;
		} catch (IOException e) {
			return 0;
		}
	}

	public static long lastModified(Path path) {
		try {
			return Files.getLastModifiedTime(path).toMillis();
		} catch (IOException e) {
			return 0L;
		}
	}

	public static String stamp() {
		return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
	}

	/** Keeps the name usable on every file system. */
	public static String safeName(String raw) {
		if (raw == null) {
			return "unnamed";
		}
		String forbidden = "\\/:*?\"<>|";
		StringBuilder out = new StringBuilder();
		for (char c : raw.trim().toCharArray()) {
			out.append(c < ' ' || forbidden.indexOf(c) >= 0 ? '_' : c);
		}
		String name = out.toString().trim();
		return name.isEmpty() ? "unnamed" : name;
	}
}
