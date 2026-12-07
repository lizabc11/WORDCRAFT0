package dev.wordcraft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Progreso guardado en config/wordcraft.json. stats: clave -> [veces vista, aciertos]. */
final class Progress {
	static final class Data {
		boolean enabled = true;
		int cooldown = 25;
		int xp = 0;
		Map<String, int[]> stats = new HashMap<>();
	}

	static Data d = new Data();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("wordcraft.json");
	}

	static void load() {
		try {
			Path f = file();
			if (Files.exists(f)) {
				Data read = GSON.fromJson(Files.readString(f), Data.class);
				if (read != null) {
					d = read;
					if (d.stats == null) d.stats = new HashMap<>();
				}
			}
		} catch (Exception e) {
			Wordcraft.LOG.error("No se pudo leer el progreso", e);
		}
	}

	static void save() {
		try {
			Files.writeString(file(), GSON.toJson(d));
		} catch (Exception e) {
			Wordcraft.LOG.error("No se pudo guardar el progreso", e);
		}
	}

	static int level() { return d.xp >= 250 ? 4 : d.xp >= 100 ? 3 : d.xp >= 30 ? 2 : 1; }

	static String levelName(int l) {
		return switch (l) { case 1 -> "Aprendiz"; case 2 -> "Explorador"; case 3 -> "Lexicógrafo"; default -> "Erudito"; };
	}

	static int[] stat(String key) { return d.stats.computeIfAbsent(key, k -> new int[2]); }

	static int seen(String key) {
		int[] s = d.stats.get(key);
		return s == null ? 0 : s[0];
	}

	static int correct(String key) {
		int[] s = d.stats.get(key);
		return s == null ? 0 : s[1];
	}
}
