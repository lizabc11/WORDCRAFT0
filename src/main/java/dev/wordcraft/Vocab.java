package dev.wordcraft;

import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Vocabulario cargado desde /wordcraft/vocab.json (se puede editar y ampliar sin tocar código). */
final class Vocab {
	static final class Verb {
		String base, past, pp, es, trigger, ex;
		int tier;
		String key() { return "v:" + base; }
	}

	static final class Word {
		String word, es, ctx, ex;
		int tier;
		String key() { return "w:" + word; }
	}

	private static final class Data {
		List<Verb> verbs;
		List<Word> words;
	}

	static List<Verb> verbs = List.of();
	static List<Word> words = List.of();

	static void load() {
		try (InputStream in = Vocab.class.getResourceAsStream("/wordcraft/vocab.json")) {
			Data d = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Data.class);
			verbs = d.verbs;
			words = d.words;
		} catch (Exception e) {
			Wordcraft.LOG.error("No se pudo cargar vocab.json", e);
		}
	}
}
