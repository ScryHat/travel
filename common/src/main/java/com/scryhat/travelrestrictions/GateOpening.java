package com.scryhat.travelrestrictions;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What happens the first time a ruined portal is lit: lightning, soul flames climbing the frame to a heartbeat, then
 * a burst out of the portal. Only for show, and all sent by the server, so clients don't need the mod.
 */
public final class GateOpening {
	/** A level, which plays its openings. Added by a mixin. */
	public interface Stage {
		List<GateOpening> travelrestrictions$openings();
	}

	public static final int DURATION = 160;
	private static final int HEARTBEAT = 20;
	/** Text above the hotbar starts fading after 2 seconds, so it's sent again until the end. */
	private static final int MESSAGE_INTERVAL = 40;
	private static final double MESSAGE_RANGE = 32;

	private final BoundingBox portal;
	private final Vec3 center;
	private int age;

	private GateOpening(BoundingBox portal) {
		this.portal = portal;
		this.center = AABB.of(portal).getCenter();
	}

	static void start(ServerLevel level, BoundingBox portal) {
		((Stage) level).travelrestrictions$openings().add(new GateOpening(portal));
	}

	/** Called every tick for each level. */
	public static void tick(ServerLevel level) {
		((Stage) level).travelrestrictions$openings().removeIf(opening -> opening.isOver(level));
	}

	private boolean isOver(ServerLevel level) {
		if (!level.getBlockState(new BlockPos(portal.minX(), portal.minY(), portal.minZ())).is(Blocks.NETHER_PORTAL)) {
			return true;
		}
		if (age % MESSAGE_INTERVAL == 0) {
			showMessage(level);
		}
		if (age == 0) {
			strike(level);
		} else if (age < DURATION) {
			climb(level);
		} else {
			burst(level);
		}
		return age++ >= DURATION;
	}

	private void strike(ServerLevel level) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
		if (bolt != null) {
			// No fire or damage.
			bolt.setVisualOnly(true);
			bolt.setPos(center.x, portal.maxY() + 2, center.z);
			level.addFreshEntity(bolt);
		}
		sound(level, SoundEvents.END_PORTAL_SPAWN, 0.6F);
	}

	private void showMessage(ServerLevel level) {
		Component message = Component.translatableWithFallback("message.travelrestrictions.gate_opened",
				"The gate remembers. Something on the other side stirs.")
				.withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
		for (ServerPlayer player : level.getPlayers(near -> near.position().closerThan(center, MESSAGE_RANGE))) {
			player.sendOverlayMessage(message);
		}
	}

	/** Flames on both sides of the frame, rising to its top. What they have passed keeps burning. */
	private void climb(ServerLevel level) {
		if (age % HEARTBEAT == 0) {
			sound(level, SoundEvents.WARDEN_HEARTBEAT, 0.7F);
		}
		boolean alongX = isAlongX();
		double bottom = portal.minY() - 1;
		double climbed = (portal.getYSpan() + 2) * (double) age / DURATION;
		double halfWidth = (alongX ? portal.getXSpan() : portal.getZSpan()) / 2.0 + 0.5;
		for (int side = -1; side <= 1; side += 2) {
			double x = center.x + (alongX ? side * halfWidth : 0);
			double z = center.z + (alongX ? 0 : side * halfWidth);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, bottom + climbed, z, 3, 0.3, 0.1, 0.3, 0.01);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, bottom + climbed * level.getRandom().nextDouble(), z,
					2, 0.3, 0.2, 0.3, 0.01);
		}
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 6,
				alongX ? halfWidth / 2 : 0.1, portal.getYSpan() / 4.0, alongX ? 0.1 : halfWidth / 2, 0.05);
	}

	private void burst(ServerLevel level) {
		boolean alongX = isAlongX();
		double spreadX = alongX ? portal.getXSpan() / 3.0 : 0.2;
		double spreadZ = alongX ? 0.2 : portal.getZSpan() / 3.0;
		level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0, 0, 0, 0);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 250,
				spreadX, portal.getYSpan() / 3.0, spreadZ, 0.6);
		level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 40,
				spreadX, portal.getYSpan() / 3.0, spreadZ, 0.15);
		sound(level, SoundEvents.ENDER_DRAGON_GROWL, 0.5F);
	}

	private boolean isAlongX() {
		return portal.getXSpan() > 1;
	}

	/** Volume 3 carries 48 blocks. */
	private void sound(ServerLevel level, SoundEvent sound, float pitch) {
		level.playSound(null, center.x, center.y, center.z, sound, SoundSource.BLOCKS, 3, pitch);
	}
}
