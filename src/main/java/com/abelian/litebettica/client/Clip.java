package com.abelian.litebettica.client;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Copy / cut buffer shared by the manager buttons. */
public final class Clip {
	private static final List<Path> PATHS = new ArrayList<>();
	private static boolean cut;

	private Clip() {
	}

	public static void set(List<Path> paths, boolean isCut) {
		PATHS.clear();
		PATHS.addAll(paths);
		cut = isCut;
	}

	public static List<Path> paths() {
		return PATHS;
	}

	public static boolean isCut() {
		return cut;
	}

	public static boolean isEmpty() {
		return PATHS.isEmpty();
	}

	/** True when {@code path} is one of the cut/copied entries (used for the cut highlight). */
	public static boolean contains(Path path) {
		return path != null && PATHS.contains(path);
	}

	public static void clear() {
		PATHS.clear();
		cut = false;
	}
}
