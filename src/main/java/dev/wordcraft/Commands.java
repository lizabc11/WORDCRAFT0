package dev.wordcraft;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

/** /wordcraft (alias /wc): quiz, diccionario, estado y ajustes. */
final class Commands {
	private static final int PAGE = 8;

	private static final class Quiz {
		String[] opts;
		int correct;
		String key;
		Component explain;
	}

	private static Quiz cur;

	private static LiteralArgumentBuilder<FabricClientCommandSource> lit(String s) {
		return LiteralArgumentBuilder.<FabricClientCommandSource>literal(s);
	}

	static void register(CommandDispatcher<FabricClientCommandSource> d) {
		LiteralCommandNode<FabricClientCommandSource> node = d.register(lit("wordcraft")
			.executes(c -> help(c.getSource()))
			.then(lit("quiz").executes(c -> quiz(c.getSource())))
			.then(lit("answer").then(RequiredArgumentBuilder.<FabricClientCommandSource, Integer>argument("n", IntegerArgumentType.integer(1, 3))
				.executes(c -> answer(c.getSource(), IntegerArgumentType.getInteger(c, "n")))))
			.then(lit("dictionary").executes(c -> dictionary(c.getSource(), 1))
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, Integer>argument("page", IntegerArgumentType.integer(1))
					.executes(c -> dictionary(c.getSource(), IntegerArgumentType.getInteger(c, "page")))))
			.then(lit("last").executes(c -> last(c.getSource())))
			.then(lit("status").executes(c -> status(c.getSource())))
			.then(lit("on").executes(c -> toggle(c.getSource(), true)))
			.then(lit("off").executes(c -> toggle(c.getSource(), false)))
			.then(lit("interval").then(RequiredArgumentBuilder.<FabricClientCommandSource, Integer>argument("seconds", IntegerArgumentType.integer(5, 600))
				.executes(c -> interval(c.getSource(), IntegerArgumentType.getInteger(c, "seconds"))))));
		d.register(lit("wc").redirect(node));
	}

	private static MutableComponent t(String s, ChatFormatting f) { return Hints.t(s, f); }

	private static int help(FabricClientCommandSource s) {
		s.sendFeedback(t("— Wordcraft —", ChatFormatting.GOLD));
		s.sendFeedback(t("/wordcraft quiz", ChatFormatting.YELLOW).append(t("  reto rápido (+3 XP)", ChatFormatting.GRAY)));
		s.sendFeedback(t("/wordcraft dictionary [página]", ChatFormatting.YELLOW).append(t("  todo lo que has visto", ChatFormatting.GRAY)));
		s.sendFeedback(t("/wordcraft last", ChatFormatting.YELLOW).append(t("  ficha del último aviso con ejemplo", ChatFormatting.GRAY)));
		s.sendFeedback(t("/wordcraft status", ChatFormatting.YELLOW).append(t("  nivel y progreso", ChatFormatting.GRAY)));
		s.sendFeedback(t("/wordcraft on|off", ChatFormatting.YELLOW).append(t("  activar o silenciar avisos", ChatFormatting.GRAY)));
		s.sendFeedback(t("/wordcraft interval <seg>", ChatFormatting.YELLOW).append(t("  tiempo mínimo entre avisos", ChatFormatting.GRAY)));
		return 1;
	}

	private static int toggle(FabricClientCommandSource s, boolean on) {
		Progress.d.enabled = on;
		Progress.save();
		s.sendFeedback(t(on ? "Avisos activados." : "Avisos silenciados (el diccionario y el quiz siguen disponibles).", ChatFormatting.GOLD));
		return 1;
	}

	private static int interval(FabricClientCommandSource s, int sec) {
		Progress.d.cooldown = sec;
		Progress.save();
		s.sendFeedback(t("Tiempo mínimo entre avisos: " + sec + " s.", ChatFormatting.GOLD));
		return 1;
	}

	private static int status(FabricClientCommandSource s) {
		int lvl = Progress.level();
		int seenV = 0, seenW = 0;
		for (Vocab.Verb v : Vocab.verbs) if (Progress.seen(v.key()) > 0) seenV++;
		for (Vocab.Word w : Vocab.words) if (Progress.seen(w.key()) > 0) seenW++;
		String next = lvl == 1 ? " (siguiente nivel a los 30 XP)" : lvl == 2 ? " (siguiente nivel a los 100 XP)" : lvl == 3 ? " (siguiente nivel a los 250 XP)" : " (nivel máximo)";
		s.sendFeedback(t("Nivel " + lvl + ": " + Progress.levelName(lvl), ChatFormatting.GOLD)
			.append(t("  –  " + Progress.d.xp + " XP" + next, ChatFormatting.GRAY)));
		s.sendFeedback(t("Verbos vistos: " + seenV + "/" + Vocab.verbs.size() + "   Palabras vistas: " + seenW + "/" + Vocab.words.size(), ChatFormatting.YELLOW));
		return 1;
	}

	private static int last(FabricClientCommandSource s) {
		if (Hints.lastVerb != null) {
			Vocab.Verb v = Hints.lastVerb;
			s.sendFeedback(t(v.base + " – " + v.past + " – " + v.pp, ChatFormatting.GOLD).append(t("  (" + v.es + ")", ChatFormatting.GRAY)));
			if (v.ex != null && !v.ex.isEmpty()) s.sendFeedback(t("» " + v.ex, ChatFormatting.WHITE));
		} else if (Hints.lastWord != null) {
			Vocab.Word w = Hints.lastWord;
			s.sendFeedback(t(w.word, ChatFormatting.AQUA).append(t("  —  " + w.es, ChatFormatting.GRAY)));
			if (w.ex != null && !w.ex.isEmpty()) s.sendFeedback(t("» " + w.ex, ChatFormatting.WHITE));
		} else {
			s.sendFeedback(t("Todavía no ha salido ningún aviso. ¡Sigue jugando!", ChatFormatting.GRAY));
		}
		return 1;
	}

	private static int dictionary(FabricClientCommandSource s, int page) {
		List<Object> seen = new ArrayList<>();
		for (Vocab.Verb v : Vocab.verbs) if (Progress.seen(v.key()) > 0) seen.add(v);
		for (Vocab.Word w : Vocab.words) if (Progress.seen(w.key()) > 0) seen.add(w);
		if (seen.isEmpty()) {
			s.sendFeedback(t("Tu diccionario está vacío. Juega un rato y vuelve.", ChatFormatting.GRAY));
			return 1;
		}
		int pages = (seen.size() + PAGE - 1) / PAGE;
		int p = Math.min(page, pages);
		s.sendFeedback(t("— Diccionario (" + p + "/" + pages + ") —", ChatFormatting.GOLD));
		for (int i = (p - 1) * PAGE; i < Math.min(seen.size(), p * PAGE); i++) {
			Object o = seen.get(i);
			MutableComponent line;
			if (o instanceof Vocab.Verb v) {
				line = t(v.base + " – " + v.past + " – " + v.pp, ChatFormatting.GOLD).append(t("  " + v.es, ChatFormatting.GRAY));
				if (v.ex != null && !v.ex.isEmpty()) line = hover(line, v.ex);
			} else {
				Vocab.Word w = (Vocab.Word) o;
				line = t(w.word, ChatFormatting.AQUA).append(t("  " + w.es, ChatFormatting.GRAY));
				if (w.ex != null && !w.ex.isEmpty()) line = hover(line, w.ex);
			}
			s.sendFeedback(line);
		}
		if (p < pages) {
			s.sendFeedback(t("[Siguiente página »]", ChatFormatting.GREEN)
				.withStyle(st -> st.withClickEvent(new ClickEvent.RunCommand("/wordcraft dictionary " + (p + 1)))));
		}
		return 1;
	}

	private static MutableComponent hover(MutableComponent c, String ex) {
		return c.withStyle(st -> st.withHoverEvent(new HoverEvent.ShowText(Component.literal(ex))));
	}

	// ---------------- Quiz ----------------

	private static int quiz(FabricClientCommandSource s) {
		int lvl = Progress.level();
		List<Vocab.Verb> verbs = new ArrayList<>();
		List<Vocab.Word> words = new ArrayList<>();
		for (Vocab.Verb v : Vocab.verbs) if (v.tier <= lvl) verbs.add(v);
		for (Vocab.Word w : Vocab.words) if (w.tier <= lvl) words.add(w);

		Quiz q = new Quiz();
		Component question;
		if (Hints.R.nextInt(10) < 6 && !verbs.isEmpty()) {
			Vocab.Verb v = Hints.pick(verbs, x -> Progress.correct(x.key()));
			boolean past = Hints.R.nextBoolean();
			String right = past ? v.past : v.pp;
			List<String> pool = new ArrayList<>();
			pool.add(v.base);
			for (Vocab.Verb o : verbs) {
				if (o == v) continue;
				pool.add(o.past);
				pool.add(o.pp);
			}
			build(q, right, pool);
			q.key = v.key();
			question = t("¿Cuál es el " + (past ? "pasado (past simple)" : "participio (past participle)") + " de '", ChatFormatting.WHITE)
				.append(t(v.base, ChatFormatting.GOLD)).append(t("' (" + v.es + ")?", ChatFormatting.WHITE));
			q.explain = t(v.base + " – " + v.past + " – " + v.pp, ChatFormatting.GOLD)
				.append(t(v.ex == null || v.ex.isEmpty() ? "" : "   » " + v.ex, ChatFormatting.GRAY));
		} else {
			Vocab.Word w = Hints.pick(words, x -> Progress.correct(x.key()));
			List<String> pool = new ArrayList<>();
			for (Vocab.Word o : words) if (o != w) pool.add(o.es);
			build(q, w.es, pool);
			q.key = w.key();
			question = t("¿Qué significa '", ChatFormatting.WHITE).append(t(w.word, ChatFormatting.AQUA)).append(t("'?", ChatFormatting.WHITE));
			q.explain = t(w.word + " = " + w.es, ChatFormatting.AQUA)
				.append(t(w.ex == null || w.ex.isEmpty() ? "" : "   » " + w.ex, ChatFormatting.GRAY));
		}
		cur = q;

		s.sendFeedback(t("— Reto Wordcraft —", ChatFormatting.GOLD));
		s.sendFeedback(question);
		for (int i = 0; i < q.opts.length; i++) {
			final int n = i + 1;
			s.sendFeedback(t(" [" + n + "] " + q.opts[i], ChatFormatting.AQUA)
				.withStyle(st -> st.withClickEvent(new ClickEvent.RunCommand("/wordcraft answer " + n))));
		}
		return 1;
	}

	/** Deja en q 3 opciones mezcladas: la correcta + 2 distractores únicos. */
	private static void build(Quiz q, String right, List<String> pool) {
		List<String> opts = new ArrayList<>();
		opts.add(right);
		Collections.shuffle(pool, Hints.R);
		for (String p : pool) {
			if (opts.size() >= 3) break;
			if (!opts.contains(p)) opts.add(p);
		}
		Collections.shuffle(opts, Hints.R);
		q.opts = opts.toArray(new String[0]);
		q.correct = opts.indexOf(right);
	}

	private static int answer(FabricClientCommandSource s, int n) {
		if (cur == null) {
			s.sendFeedback(t("No hay ningún reto activo. Usa /wordcraft quiz.", ChatFormatting.GRAY));
			return 0;
		}
		Quiz q = cur;
		cur = null;
		if (n - 1 >= q.opts.length) {
			s.sendFeedback(t("Esa opción no existe.", ChatFormatting.GRAY));
			cur = q;
			return 0;
		}
		var player = Minecraft.getInstance().player;
		if (n - 1 == q.correct) {
			Progress.stat(q.key)[1]++;
			Hints.gainXp(3);
			Progress.save();
			if (player != null) player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
			s.sendFeedback(t("¡Correcto! +3 XP", ChatFormatting.GREEN));
		} else {
			if (player != null) player.playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
			s.sendFeedback(t("Casi. La respuesta era: " + q.opts[q.correct], ChatFormatting.RED));
		}
		s.sendFeedback(q.explain);
		s.sendFeedback(t("[Otro reto]", ChatFormatting.GREEN)
			.withStyle(st -> st.withClickEvent(new ClickEvent.RunCommand("/wordcraft quiz"))));
		return 1;
	}
}
