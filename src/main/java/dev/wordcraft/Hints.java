package dev.wordcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;

/** Elige y muestra los avisos de vocabulario (barra de acción, discretos). */
final class Hints {
	static final Random R = new Random();
	static long lastHint = 0;
	static Vocab.Verb lastVerb;
	static Vocab.Word lastWord;

	static MutableComponent t(String s, ChatFormatting f) {
		return Component.literal(s).withStyle(f);
	}

	static boolean ready() {
		return Progress.d.enabled && System.currentTimeMillis() - lastHint >= Progress.d.cooldown * 1000L;
	}

	/** Pesa más lo que has visto menos. */
	static <T> T pick(List<T> list, ToIntFunction<T> seen) {
		if (list.isEmpty()) return null;
		double total = 0;
		double[] w = new double[list.size()];
		for (int i = 0; i < w.length; i++) {
			w[i] = 1.0 / (1 + seen.applyAsInt(list.get(i)));
			total += w[i];
		}
		double r = R.nextDouble() * total;
		for (int i = 0; i < w.length; i++) {
			r -= w[i];
			if (r <= 0) return list.get(i);
		}
		return list.get(list.size() - 1);
	}

	/** Verbo asociado a una acción del jugador (break, eat, swim...). */
	static void trigger(String trig) {
		if (!ready()) return;
		int lvl = Progress.level();
		List<Vocab.Verb> c = new ArrayList<>();
		for (Vocab.Verb v : Vocab.verbs) {
			if (v.tier <= lvl && trig.equals(v.trigger)) c.add(v);
		}
		Vocab.Verb v = pick(c, x -> Progress.seen(x.key()));
		if (v != null) showVerb(v);
	}

	static void showVerb(Vocab.Verb v) {
		lastVerb = v;
		lastWord = null;
		markSeen(v.key());
		MutableComponent m = t(v.base, ChatFormatting.GOLD)
			.append(t("  –  ", ChatFormatting.DARK_GRAY))
			.append(t(v.past, ChatFormatting.YELLOW))
			.append(t("  –  ", ChatFormatting.DARK_GRAY))
			.append(t(v.pp, ChatFormatting.YELLOW))
			.append(t("   (" + v.es + ")", ChatFormatting.GRAY));
		overlay(m);
	}

	static void showWord(Vocab.Word w) {
		lastWord = w;
		lastVerb = null;
		markSeen(w.key());
		MutableComponent m = t(w.word, ChatFormatting.AQUA)
			.append(t("  —  ", ChatFormatting.DARK_GRAY))
			.append(t(w.es, ChatFormatting.GRAY));
		overlay(m);
	}

	private static void markSeen(String key) {
		int[] s = Progress.stat(key);
		if (s[0] == 0) gainXp(1);
		s[0]++;
		lastHint = System.currentTimeMillis();
		Progress.save();
	}

	static void overlay(Component c) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null) p.displayClientMessage(c, true);
	}

	static void gainXp(int n) {
		int before = Progress.level();
		Progress.d.xp += n;
		int after = Progress.level();
		LocalPlayer p = Minecraft.getInstance().player;
		if (after > before && p != null) {
			p.displayClientMessage(
				t("[Wordcraft] ", ChatFormatting.GOLD)
					.append(t("¡Subiste de nivel! Ahora eres " + Progress.levelName(after) + " (nivel " + after + "). Vendrán palabras más raras.", ChatFormatting.YELLOW)),
				false);
		}
	}

	/** Contextos del entorno que están activos ahora mismo. */
	static List<String> contexts(LocalPlayer p, ClientLevel lv) {
		List<String> c = new ArrayList<>();
		c.add("any");
		if (lv.isThundering()) c.add("thunder");
		else if (lv.isRaining()) c.add("rain");

		if (lv.dimension() == Level.NETHER) c.add("nether");
		else if (lv.dimension() == Level.END) c.add("end");
		else if (lv.dimension() == Level.OVERWORLD) {
			long t = lv.getDayTime() % 24000L;
			if (t >= 12000 && t < 13500) c.add("dusk");
			else if (t >= 13500 && t < 22500) c.add("night");
			else if (t >= 22500 || t < 1000) c.add("dawn");
			if (p.getY() < 55 && !lv.canSeeSky(p.blockPosition())) c.add("cave");
			if (p.getY() < 0) c.add("deep");
			if (p.getY() > 120) c.add("high");
		}
		if (p.isUnderWater()) c.add("water");
		if (p.isOnFire()) c.add("fire");
		if (p.getHealth() <= 6) c.add("low_health");
		return c;
	}

	/** Cada cierto tiempo: palabra rara del entorno (70%) o un verbo suelto (30%). */
	static void ambient(LocalPlayer p, ClientLevel lv) {
		if (!Progress.d.enabled) return;
		if (System.currentTimeMillis() - lastHint < Math.max(90, Progress.d.cooldown * 3L) * 1000L) return;
		int lvl = Progress.level();
		if (R.nextInt(10) < 7) {
			List<String> ctx = contexts(p, lv);
			List<Vocab.Word> c = new ArrayList<>();
			for (Vocab.Word w : Vocab.words) {
				if (w.tier <= lvl && ctx.contains(w.ctx)) c.add(w);
			}
			// Preferimos contextos específicos sobre "any".
			List<Vocab.Word> specific = c.stream().filter(w -> !"any".equals(w.ctx)).toList();
			Vocab.Word w = pick(specific.isEmpty() ? c : specific, x -> Progress.seen(x.key()));
			if (w != null) { showWord(w); return; }
		}
		List<Vocab.Verb> loose = new ArrayList<>();
		for (Vocab.Verb v : Vocab.verbs) {
			if (v.tier <= lvl && (v.trigger == null || v.trigger.isEmpty())) loose.add(v);
		}
		Vocab.Verb v = pick(loose, x -> Progress.seen(x.key()));
		if (v != null) showVerb(v);
	}
}
