package com.abelian.litebettica.client;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.abelian.litebettica.Litebettica;
import com.abelian.litebettica.client.fs.SortMode;

import net.fabricmc.loader.api.FabricLoader;

public final class LitebetticaConfig {
	private static final LitebetticaConfig INSTANCE = new LitebetticaConfig();

	public SortMode sort = SortMode.NAME;
	public String tempFolder = "TEMP";
	public int trashKeepDays = 30;
	/** Delete moves entries into the recycle bin; false = Litematica's own permanent delete. */
	public boolean deleteToTrash = true;
	/** Double clicking a schematic file loads it, like Litematica's "Load Schematic" button. */
	public boolean doubleClickLoad = true;
	/** Info strip under the list: false = one summary line, true = all of Litematica's fields. */
	public boolean infoDetailed = true;

	private LitebetticaConfig() {
	}

	public static LitebetticaConfig get() {
		return INSTANCE;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(Litebettica.MOD_ID + ".properties");
	}

	public static void load() {
		Properties props = new Properties();
		Path file = path();
		if (Files.isRegularFile(file)) {
			try (InputStream in = Files.newInputStream(file)) {
				props.load(in);
			} catch (Exception e) {
				Litebettica.LOGGER.warn("Cannot read config", e);
			}
		}
		INSTANCE.sort = SortMode.of(props.getProperty("sort", INSTANCE.sort.name()));
		INSTANCE.tempFolder = props.getProperty("tempFolder", INSTANCE.tempFolder);
		INSTANCE.trashKeepDays = parseInt(props.getProperty("trashKeepDays"), INSTANCE.trashKeepDays);
		INSTANCE.deleteToTrash = Boolean.parseBoolean(props.getProperty("deleteToTrash",
				String.valueOf(INSTANCE.deleteToTrash)));
		INSTANCE.doubleClickLoad = Boolean.parseBoolean(props.getProperty("doubleClickLoad",
				String.valueOf(INSTANCE.doubleClickLoad)));
		INSTANCE.infoDetailed = Boolean.parseBoolean(props.getProperty("infoDetailed",
				String.valueOf(INSTANCE.infoDetailed)));
	}

	public static void save() {
		Properties props = new Properties();
		props.setProperty("sort", INSTANCE.sort.name());
		props.setProperty("tempFolder", INSTANCE.tempFolder);
		props.setProperty("trashKeepDays", String.valueOf(INSTANCE.trashKeepDays));
		props.setProperty("deleteToTrash", String.valueOf(INSTANCE.deleteToTrash));
		props.setProperty("doubleClickLoad", String.valueOf(INSTANCE.doubleClickLoad));
		props.setProperty("infoDetailed", String.valueOf(INSTANCE.infoDetailed));
		try (OutputStream out = Files.newOutputStream(path())) {
			props.store(out, "Litebettica");
		} catch (Exception e) {
			Litebettica.LOGGER.warn("Cannot write config", e);
		}
	}

	private static int parseInt(String value, int fallback) {
		try {
			return Integer.parseInt(value);
		} catch (Exception e) {
			return fallback;
		}
	}
}
