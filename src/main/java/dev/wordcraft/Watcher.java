package dev.wordcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Detecta acciones del jugador y dispara el verbo irregular correspondiente. */
final class Watcher {
	private static boolean wasSleeping, wasSwimming, wasSprinting, wasFlying, wasPassenger, wasBurning;
	private static boolean wasUsing, wasAirborne, lastUseFood;
	private static float lastHealth = -1;
	private static double minVy;
	private static int lastUseRemaining, lastUseTicks, tickCount;
	private static Item lastUseItem = Items.AIR;
	private static BlockPos targetPos;
	private static BlockState targetState;
	private static int targetAge;

	private static void reset() {
		wasSleeping = wasSwimming = wasSprinting = wasFlying = wasPassenger = wasBurning = false;
		wasUsing = wasAirborne = false;
		lastHealth = -1;
		minVy = 0;
		tickCount = 0;
		targetPos = null;
	}

	static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		ClientLevel lv = mc.level;
		if (p == null || lv == null) { reset(); return; }
		tickCount++;

		// Dormir / despertar
		boolean sleeping = p.isSleeping();
		if (sleeping && !wasSleeping) Hints.trigger("sleep");
		if (!sleeping && wasSleeping) Hints.trigger("wake");
		wasSleeping = sleeping;

		// Nadar
		boolean swimming = p.isSwimming();
		if (swimming && !wasSwimming) Hints.trigger("swim");
		wasSwimming = swimming;

		// Correr
		boolean sprinting = p.isSprinting();
		if (sprinting && !wasSprinting) Hints.trigger("run");
		wasSprinting = sprinting;

		// Volar con elytra
		boolean flying = p.isFallFlying();
		if (flying && !wasFlying) Hints.trigger("fly");
		wasFlying = flying;

		// Montar
		boolean passenger = p.isPassenger();
		if (passenger && !wasPassenger) Hints.trigger("ride");
		wasPassenger = passenger;

		// Arder
		boolean burning = p.isOnFire();
		if (burning && !wasBurning) Hints.trigger("burn");
		wasBurning = burning;

		// Daño
		float health = p.getHealth();
		if (lastHealth >= 0 && health <= lastHealth - 1.0f) Hints.trigger("hurt");
		lastHealth = health;

		// Caída: velocidad vertical muy negativa y luego aterrizar
		if (!p.onGround()) {
			minVy = Math.min(minVy, p.getDeltaMovement().y);
			wasAirborne = true;
		} else {
			if (wasAirborne && minVy < -0.9) Hints.trigger("fall");
			wasAirborne = false;
			minVy = 0;
		}

		// Comer / beber / disparar: se decide al soltar el uso del objeto
		boolean using = p.isUsingItem();
		if (using) {
			lastUseRemaining = p.getUseItemRemainingTicks();
			lastUseTicks = p.getTicksUsingItem();
			lastUseItem = p.getUseItem().getItem();
			lastUseFood = p.getUseItem().has(DataComponents.FOOD);
		} else if (wasUsing) {
			boolean finished = lastUseRemaining <= 1;
			boolean drinkable = lastUseItem == Items.POTION || lastUseItem == Items.MILK_BUCKET || lastUseItem == Items.HONEY_BOTTLE;
			if (finished && drinkable) Hints.trigger("drink");
			else if (finished && lastUseFood) Hints.trigger("eat");
			else if (lastUseItem == Items.BOW && lastUseTicks >= 5) Hints.trigger("shoot");
			else if (lastUseItem == Items.SNOWBALL || lastUseItem == Items.ENDER_PEARL || lastUseItem == Items.EGG) Hints.trigger("shoot");
		}
		wasUsing = using;

		// Romper bloques: el bloque que mirabas se convierte en aire
		if (targetPos != null) {
			targetAge++;
			if (targetAge <= 10 && !targetState.isAir() && lv.getBlockState(targetPos).isAir()
				&& p.blockPosition().distSqr(targetPos) < 64) {
				onBreak(targetState);
				targetPos = null;
			} else if (targetAge > 10) {
				targetPos = null;
			}
		}
		HitResult hr = mc.hitResult;
		if (hr instanceof BlockHitResult bhr && hr.getType() == HitResult.Type.BLOCK) {
			BlockPos bp = bhr.getBlockPos();
			BlockState bs = lv.getBlockState(bp);
			if (!bs.isAir()) {
				targetPos = bp.immutable();
				targetState = bs;
				targetAge = 0;
			}
		}

		// Aviso ambiental cada ~45 segundos
		if (tickCount % (20 * 45) == 0) Hints.ambient(p, lv);
	}

	private static boolean isOre(BlockState st) {
		return st.is(Blocks.COAL_ORE) || st.is(Blocks.DEEPSLATE_COAL_ORE)
			|| st.is(Blocks.IRON_ORE) || st.is(Blocks.DEEPSLATE_IRON_ORE)
			|| st.is(Blocks.COPPER_ORE) || st.is(Blocks.DEEPSLATE_COPPER_ORE)
			|| st.is(Blocks.GOLD_ORE) || st.is(Blocks.DEEPSLATE_GOLD_ORE) || st.is(Blocks.NETHER_GOLD_ORE)
			|| st.is(Blocks.REDSTONE_ORE) || st.is(Blocks.DEEPSLATE_REDSTONE_ORE)
			|| st.is(Blocks.EMERALD_ORE) || st.is(Blocks.DEEPSLATE_EMERALD_ORE)
			|| st.is(Blocks.LAPIS_ORE) || st.is(Blocks.DEEPSLATE_LAPIS_ORE)
			|| st.is(Blocks.DIAMOND_ORE) || st.is(Blocks.DEEPSLATE_DIAMOND_ORE)
			|| st.is(Blocks.NETHER_QUARTZ_ORE) || st.is(Blocks.ANCIENT_DEBRIS);
	}

	static void onBreak(BlockState state) {
		if (isOre(state)) {
			Hints.trigger("find");
		} else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			Hints.trigger("dig");
		} else {
			Hints.trigger("break");
		}
	}

	static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide() && player.getItemInHand(hand).getItem() instanceof BlockItem) {
			Hints.trigger("build");
		}
		return InteractionResult.PASS;
	}

	static InteractionResult onAttack(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
		if (level.isClientSide()) Hints.trigger("hit");
		return InteractionResult.PASS;
	}
}
