package com.scryhat.travel;

import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The blocks that players walk faster on, and by how many percent. Saved with the world, for all its dimensions.
 * Blocks are kept by id, so those of a mod that is missing for a while aren't lost.
 */
public final class PathSpeeds extends SavedData {
	public static final int MIN_PERCENT = 1;
	public static final int MAX_PERCENT = 1000;

	private static final Codec<PathSpeeds> CODEC = Codec
			.unboundedMap(Identifier.CODEC, Codec.intRange(MIN_PERCENT, MAX_PERCENT))
			.fieldOf("blocks").codec()
			.xmap(PathSpeeds::new, data -> data.percents);

	/** No data fixer: Fabric API and NeoForge both allow null for mods' own data. */
	public static final SavedDataType<PathSpeeds> TYPE = new SavedDataType<>(Travel.id("path_speeds"),
			() -> new PathSpeeds(Map.of()), CODEC, null);

	/** The modifier of the player's movement speed. The game itself tells the client about it. */
	public static final Identifier MODIFIER = Travel.id("path_speed");

	private final Map<Identifier, Integer> percents;

	private PathSpeeds(Map<Identifier, Integer> percents) {
		this.percents = new TreeMap<>(percents);
	}

	public static PathSpeeds of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** How many percent faster players walk on each block, sorted by id. */
	public Map<Identifier, Integer> all() {
		return Collections.unmodifiableMap(percents);
	}

	public void set(Identifier block, int percent) {
		percents.put(block, percent);
		setDirty();
	}

	/** Returns whether the block had a speed. */
	public boolean remove(Identifier block) {
		boolean removed = percents.remove(block) != null;
		if (removed) {
			setDirty();
		}
		return removed;
	}

	private int percent(Block block) {
		return percents.isEmpty() ? 0 : percents.getOrDefault(BuiltInRegistries.BLOCK.getKey(block), 0);
	}

	/** Called every tick: gives the player the speed of the block under their feet. */
	public static void update(ServerPlayer player) {
		boolean walks = !player.isSpectator() && !player.getAbilities().flying && !player.isPassenger()
				&& !player.isInLiquid() && !player.isFallFlying();
		if (walks && !player.onGround()) {
			// In a jump. The speed stays until they land, or they would slow down for a moment at every landing.
			return;
		}
		int percent = walks ? of(player.level().getServer()).percent(player.level().getBlockState(player.getOnPos()).getBlock()) : 0;

		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		AttributeModifier current = speed.getModifier(MODIFIER);
		double amount = percent / 100.0;
		// Only when it changes: each change is sent to clients.
		if (amount == (current == null ? 0 : current.amount())) {
			return;
		}
		speed.removeModifier(MODIFIER);
		if (percent != 0) {
			// Transient, so it isn't saved with the player. Of the total, so sprinting and Speed are that much faster too.
			speed.addTransientModifier(
					new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
