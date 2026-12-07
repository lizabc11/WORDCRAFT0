package dev.wordcraft;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Llama a métodos de Minecraft por nombre, probando varias alternativas (los nombres cambian entre versiones). */
final class Compat {
	static final Object MISSING = new Object();
	private static boolean warned = false;

	private static boolean accepts(Class<?> t, Object a) {
		if (t == boolean.class) return a instanceof Boolean;
		if (t == int.class) return a instanceof Integer;
		if (t == long.class) return a instanceof Long;
		if (t == float.class) return a instanceof Float;
		if (t == double.class) return a instanceof Double;
		return a == null || t.isInstance(a);
	}

	static Object call(Object target, String name, Object... args) {
		if (target == null) return MISSING;
		for (Method m : target.getClass().getMethods()) {
			if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
			Class<?>[] pt = m.getParameterTypes();
			boolean ok = true;
			for (int i = 0; i < pt.length; i++) {
				if (!accepts(pt[i], args[i])) { ok = false; break; }
			}
			if (!ok) continue;
			try {
				try { m.setAccessible(true); } catch (Exception ignored) { }
				return m.invoke(target, args);
			} catch (Exception e) {
				// probamos con la siguiente coincidencia
			}
		}
		return MISSING;
	}

	static Object field(Object target, String name) {
		try {
			return target.getClass().getField(name).get(target);
		} catch (Exception e) {
			return null;
		}
	}

	private static void warnOnce(String what) {
		if (!warned) {
			warned = true;
			Wordcraft.LOG.warn("Wordcraft: no se pudo mostrar un mensaje ({}). Avísale a quien mantiene el mod.", what);
		}
	}

	/** Mensaje en la barra de acción (sobre la hotbar). */
	static void overlay(Component c) {
		Minecraft mc = Minecraft.getInstance();
		Object p = mc.player;
		if (p == null) return;
		if (call(p, "sendOverlayMessage", c) != MISSING) return;
		if (call(p, "displayClientMessage", c, true) != MISSING) return;
		Object gui = field(mc, "gui");
		if (call(gui, "setOverlayMessage", c, true) != MISSING) return;
		warnOnce("overlay");
	}

	/** Mensaje en el chat. */
	static void chat(Component c) {
		Minecraft mc = Minecraft.getInstance();
		Object p = mc.player;
		if (p == null) return;
		if (call(p, "sendSystemMessage", c) != MISSING) return;
		if (call(p, "displayClientMessage", c, false) != MISSING) return;
		Object gui = field(mc, "gui");
		Object chat = call(gui, "getChat");
		if (chat != MISSING && call(chat, "addMessage", c) != MISSING) return;
		warnOnce("chat");
	}

	/** Hora del día en ticks (0-23999), o -1 si no se puede obtener. */
	static long dayTime(Object level) {
		for (String n : new String[] {"getDayTime", "getDefaultClockTime", "getGameTime"}) {
			Object r = call(level, n);
			if (r instanceof Number num) return Math.floorMod(num.longValue(), 24000L);
		}
		return -1;
	}
}
