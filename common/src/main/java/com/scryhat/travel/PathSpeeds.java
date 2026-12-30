package com.scryhat.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The blocks that players walk faster on. Saved with the world, for all its dimensions. Blocks are kept by id, so
 * those of a mod that is missing for a while aren't lost. {@link PathWalk} gives players the speed.
 */
public final class PathSpeeds extends SavedData {
	public static final int MIN_PERCENT = 1;
	public static final int MAX_PERCENT = 1000;
	/** An hour. */
	public static final int MAX_TICKS = 60 * 60 * 20;

	/**
	 * What walking on a block does.
	 *
	 * @param percent how much faster players get
	 * @param delay how many ticks they have to be on the block before they do
	 * @param duration for how many ticks they stay that fast after leaving it
	 */
	public record Speed(int percent, int delay, int duration) {
		private static final Codec<Integer> PERCENT = Codec.intRange(MIN_PERCENT, MAX_PERCENT);
		private static final Codec<Integer> TICKS = Codec.intRange(0, MAX_TICKS);

		/** Test builds of 0.3.0 saved only the percentage. */
		static final Codec<Speed> CODEC = Codec.withAlternative(
				RecordCodecBuilder.create(i -> i.group(
						PERCENT.fieldOf("percent").forGetter(Speed::percent),
						TICKS.optionalFieldOf("delay", 0).forGetter(Speed::delay),
						TICKS.optionalFieldOf("duration", 0).forGetter(Speed::duration)
				).apply(i, Speed::new)),
				PERCENT.xmap(percent -> new Speed(percent, 0, 0), Speed::percent));

		public Speed withPercent(int newPercent) {
			return new Speed(newPercent, delay, duration);
		}

		public Speed withDelay(int newDelay) {
			return new Speed(percent, newDelay, duration);
		}

		public Speed withDuration(int newDuration) {
			return new Speed(percent, delay, newDuration);
		}
	}

	private static final Codec<PathSpeeds> CODEC = Codec.unboundedMap(Identifier.CODEC, Speed.CODEC)
			.fieldOf("blocks").codec()
			.xmap(PathSpeeds::new, data -> data.speeds);

	/** No data fixer: Fabric API and NeoForge both allow null for mods' own data. */
	public static final SavedDataType<PathSpeeds> TYPE = new SavedDataType<>(Travel.id("path_speeds"),
			() -> new PathSpeeds(Map.of()), CODEC, null);

	private final Map<Identifier, Speed> speeds;

	private PathSpeeds(Map<Identifier, Speed> speeds) {
		this.speeds = new TreeMap<>(speeds);
	}

	public static PathSpeeds of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** The speed of each block that has one, sorted by id. */
	public Map<Identifier, Speed> all() {
		return Collections.unmodifiableMap(speeds);
	}

	public void set(Identifier block, Speed speed) {
		speeds.put(block, speed);
		setDirty();
	}

	/** Returns whether the block had a speed. */
	public boolean remove(Identifier block) {
		boolean removed = speeds.remove(block) != null;
		if (removed) {
			setDirty();
		}
		return removed;
	}
}
