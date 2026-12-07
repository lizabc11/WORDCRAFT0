package dev.wordcraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Wordcraft implements ClientModInitializer {
	public static final String ID = "wordcraft";
	public static final Logger LOG = LoggerFactory.getLogger(ID);

	@Override
	public void onInitializeClient() {
		Vocab.load();
		Progress.load();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));
		ClientTickEvents.END_CLIENT_TICK.register(Watcher::tick);
		ClientPlayerBlockBreakEvents.AFTER.register(Watcher::onBreak);
		UseBlockCallback.EVENT.register(Watcher::onUseBlock);
		AttackEntityCallback.EVENT.register(Watcher::onAttack);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Progress.save());

		LOG.info("Wordcraft cargado: {} verbos, {} palabras", Vocab.verbs.size(), Vocab.words.size());
	}
}
