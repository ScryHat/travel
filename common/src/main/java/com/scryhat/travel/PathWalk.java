package com.scryhat.travel;

import com.scryhat.travel.PathSpeeds.Speed;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

/** One player's walk over the {@link PathSpeeds}: how long they've been on a block, and which ones speed them up. */
public final class PathWalk {
	/** Every player on the server is one. */
	public interface Walker {
		PathWalk travel$pathWalk();
	}

	/** The modifier of the player's movement speed. The game itself tells the client about it. */
	public static final Identifier MODIFIER = Travel.id("path_speed");

	/** The kind of block the player is on, or null if they aren't walking. */
	private @Nullable Identifier block;
	/** How many ticks they've been on it. */
	private int ticks;
	/** The blocks that speed the player up now, and for how many ticks each still does once the player has left it. */
	private final Map<Identifier, Integer> active = new HashMap<>();

	/** Called every tick. */
	public static void update(ServerPlayer player) {
		((Walker) player).travel$pathWalk().tick(player);
	}

	private void tick(ServerPlayer player) {
		Map<Identifier, Speed> speeds = PathSpeeds.of(player.level().getServer()).all();
		Identifier now = blockOf(player);
		ticks = now != null && now.equals(block) ? ticks + 1 : 0;
		block = now;

		// Those of blocks the player has left run out, and removed settings stop at once.
		active.keySet().removeIf(id -> !speeds.containsKey(id) || !id.equals(block) && active.get(id) <= 0);
		active.replaceAll((id, left) -> Math.min(left - 1, speeds.get(id).duration()));
		Speed here = block == null ? null : speeds.get(block);
		// Coming back while it still lasts doesn't need the delay again.
		if (here != null && (ticks >= here.delay() || active.containsKey(block))) {
			active.put(block, here.duration());
		}

		int percent = 0;
		for (Identifier id : active.keySet()) {
			percent = Math.max(percent, speeds.get(id).percent());
		}
		apply(player, percent);
	}

	private @Nullable Identifier blockOf(ServerPlayer player) {
		if (player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.isInLiquid()
				|| player.isFallFlying()) {
			return null;
		}
		if (!player.onGround()) {
			// In a jump they are still on the block they jumped from, or every jump would interrupt the speed.
			return player.onClimbable() ? null : block;
		}
		return BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(player.getOnPos()).getBlock());
	}

	private static void apply(ServerPlayer player, int percent) {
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
