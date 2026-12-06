package com.abelian.litebettica.client.api;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import com.abelian.litebettica.Litebettica;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Thin, defensive bridge to Litematica. Everything is reflective so the addon never
 * hard-links against a specific Litematica build (the fork changes often).
 */
public final class Litematica {
	private static final Class<?> DATA_MANAGER = cls("fi.dy.masa.litematica.data.DataManager");
	private static final Class<?> SCHEMATIC = cls("fi.dy.masa.litematica.schematic.LitematicaSchematic");
	private static final Class<?> HOLDER = cls("fi.dy.masa.litematica.data.SchematicHolder");
	private static final Class<?> PLACEMENT = cls("fi.dy.masa.litematica.schematic.placement.SchematicPlacement");
	private static final Class<?> METADATA = cls("fi.dy.masa.litematica.schematic.SchematicMetadata");

	private static final Map<String, Meta> CACHE = new HashMap<>();

	private Litematica() {
	}

	/** Looks a class up without running its static initializer. */
	private static Class<?> cls(String name) {
		try {
			return Class.forName(name, false, Litematica.class.getClassLoader());
		} catch (Throwable t) {
			return null;
		}
	}

	public static boolean available() {
		return DATA_MANAGER != null && SCHEMATIC != null;
	}

	public static File schematicsDir() {
		try {
			Object dir = DATA_MANAGER.getMethod("getSchematicsBaseDirectory").invoke(null);
			if (dir instanceof File file) {
				return file;
			}
		} catch (Throwable t) {
			Litebettica.LOGGER.error("Cannot read the Litematica schematic directory", t);
		}
		Minecraft mc = Minecraft.getInstance();
		return new File(mc.gameDirectory, "schematics");
	}

	/**
	 * Loads a schematic file into Litematica's memory (and optionally creates a placement),
	 * mirroring what the vanilla "Load Schematic" button does.
	 */
	public static boolean load(Path file) {
		Minecraft mc = Minecraft.getInstance();
		try {
			File dir = file.getParent().toFile();
			Object schematic = SCHEMATIC.getMethod("createFromFile", File.class, String.class)
					.invoke(null, dir, file.getFileName().toString());
			if (schematic == null) {
				return false;
			}
			Object holder = HOLDER.getMethod("getInstance").invoke(null);
			holder.getClass().getMethod("addSchematic", SCHEMATIC, boolean.class).invoke(holder, schematic, true);

			boolean createPlacement = (Boolean) DATA_MANAGER.getMethod("getCreatePlacementOnLoad").invoke(null);
			if (createPlacement && mc.player != null) {
				BlockPos pos = BlockPos.containing(mc.player.position());
				Object meta = SCHEMATIC.getMethod("getMetadata").invoke(schematic);
				String name = (String) METADATA.getMethod("getName").invoke(meta);
				Object placement = PLACEMENT.getMethod("createFor", SCHEMATIC, BlockPos.class, String.class, boolean.class, boolean.class)
						.invoke(null, schematic, pos, name, true, true);
				Object manager = DATA_MANAGER.getMethod("getSchematicPlacementManager").invoke(null);
				manager.getClass().getMethod("addSchematicPlacement", PLACEMENT, boolean.class).invoke(manager, placement, true);
				manager.getClass().getMethod("setSelectedSchematicPlacement", PLACEMENT).invoke(manager, placement);
			}
			return true;
		} catch (Throwable t) {
			Litebettica.LOGGER.error("Failed to load schematic {}", file, t);
			return false;
		}
	}

	/**
	 * Saves the current Litematica area selection as a .litematic file.
	 *
	 * <p>The parameter types of createFromWorld are taken from the method itself instead of
	 * being hard coded, because Minecraft class names are remapped on the shipped jar.
	 */
	public static boolean saveSelection(Path dir, String name) {
		Minecraft mc = Minecraft.getInstance();
		try {
			Object selectionManager = DATA_MANAGER.getMethod("getSelectionManager").invoke(null);
			Object area = selectionManager.getClass().getMethod("getCurrentSelection").invoke(selectionManager);
			if (area == null || mc.level == null || mc.player == null) {
				return false;
			}
			Method create = null;
			for (Method candidate : SCHEMATIC.getMethods()) {
				if (candidate.getName().equals("createFromWorld") && candidate.getParameterCount() == 5) {
					create = candidate;
					break;
				}
			}
			if (create == null) {
				return false;
			}
			Class<?>[] params = create.getParameterTypes();
			Object saveInfo = params[2].getConstructor(boolean.class, boolean.class).newInstance(false, false);
			Object consumer = Proxy.newProxyInstance(Litematica.class.getClassLoader(), new Class<?>[] {params[4]},
					new SilentConsumer());
			Object schematic = create.invoke(null, mc.level, area, saveInfo, mc.player.getName().getString(), consumer);
			if (schematic == null) {
				return false;
			}
			Files.createDirectories(dir);
			return (Boolean) SCHEMATIC.getMethod("writeToFile", File.class, String.class, boolean.class)
					.invoke(schematic, dir.toFile(), name, true);
		} catch (Throwable t) {
			Litebettica.LOGGER.error("Failed to save schematic to {}", dir, t);
			return false;
		}
	}

	/**
	 * Renames the schematic name stored <em>inside</em> the file, exactly like Litematica's own
	 * rename button in the schematic manager does: load the schematic, set the metadata name and
	 * the modification time, then write it back into the same file.
	 */
	public static boolean renameMetadata(Path file, String newName) {
		if (file == null || newName == null || newName.isBlank()) {
			return false;
		}
		try {
			File dir = file.toAbsolutePath().getParent().toFile();
			String fileName = file.getFileName().toString();
			Object schematic = SCHEMATIC.getMethod("createFromFile", File.class, String.class)
					.invoke(null, dir, fileName);
			if (schematic == null) {
				return false;
			}
			Object metadata = SCHEMATIC.getMethod("getMetadata").invoke(schematic);
			if (metadata == null) {
				return false;
			}
			metadata.getClass().getMethod("setName", String.class).invoke(metadata, newName);
			metadata.getClass().getMethod("setTimeModifiedToNow").invoke(metadata);
			return (Boolean) SCHEMATIC.getMethod("writeToFile", File.class, String.class, boolean.class)
					.invoke(schematic, dir, fileName, true);
		} catch (Throwable t) {
			Litebettica.LOGGER.error("Failed to rename schematic metadata of {}", file, t);
			return false;
		}
	}

	/** Metadata of a schematic file, cached per path + modification time. */
	public static Meta meta(Path file) {
		String key = file.toString();
		long stamp = 0L;
		try {
			stamp = Files.getLastModifiedTime(file).toMillis();
		} catch (Exception ignored) {
		}
		Meta cached = CACHE.get(key);
		if (cached != null && cached.stamp() == stamp) {
			return cached;
		}
		if (CACHE.size() > 256) {
			CACHE.clear();
		}
		Meta meta = readMeta(file, stamp);
		if (meta != null) {
			CACHE.put(key, meta);
		}
		return meta;
	}

	private static Meta readMeta(Path file, long stamp) {
		try {
			File dir = file.toAbsolutePath().getParent().toFile();
			Object data = SCHEMATIC.getMethod("readMetadataFromFile", File.class, String.class)
					.invoke(null, dir, file.getFileName().toString());
			if (data == null) {
				return null;
			}
			String name = (String) call(data, "getName", "");
			String author = (String) call(data, "getAuthor", "");
			int blocks = (Integer) call(data, "getTotalBlocks", 0);
			long modified = (Long) call(data, "getTimeModified", 0L);
			long created = (Long) call(data, "getTimeCreated", 0L);
			int sx = 0;
			int sy = 0;
			int sz = 0;
			Object size = call(data, "getEnclosingSize", null);
			if (size != null) {
				sx = (Integer) size.getClass().getMethod("getX").invoke(size);
				sy = (Integer) size.getClass().getMethod("getY").invoke(size);
				sz = (Integer) size.getClass().getMethod("getZ").invoke(size);
			}
			return new Meta(name, author, sx, sy, sz, blocks, created, modified, stamp);
		} catch (Throwable t) {
			Litebettica.LOGGER.warn("Cannot read metadata of {}", file, t);
			return null;
		}
	}

	private static Object call(Object target, String method, Object fallback) {
		try {
			return target.getClass().getMethod(method).invoke(target);
		} catch (Throwable t) {
			return fallback;
		}
	}

	/** The handful of metadata fields the manager shows. */
	public record Meta(String name, String author, int sizeX, int sizeY, int sizeZ, int blocks, long created,
			long modified, long stamp) {
	}

	private static final class SilentConsumer implements InvocationHandler {
		@Override
		public Object invoke(Object proxy, Method method, Object[] args) {
			return null;
		}
	}
}
