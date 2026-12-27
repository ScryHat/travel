package com.scryhat.travelrework;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.jspecify.annotations.Nullable;

/**
 * Where portals lead, and which ruined portals have been opened. Saved with the world. Links are never removed, so
 * exits never move.
 */
public final class PortalLinks extends SavedData {
	/**
	 * One portal's exit in the other dimension.
	 *
	 * @param dimension the dimension the portal is in: the Overworld or the Nether
	 * @param area its portal blocks. Any portal touching this counts as the same portal, even if rebuilt in another size
	 * @param exit the exit's portal blocks, without the frame
	 * @param exitAxis the horizontal direction the exit is wide in
	 */
	public record Link(ResourceKey<Level> dimension, BoundingBox area, BoundingBox exit, Direction.Axis exitAxis) {
		static final Codec<Link> CODEC = RecordCodecBuilder.create(i -> i.group(
				ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Link::dimension),
				BoundingBox.CODEC.fieldOf("area").forGetter(Link::area),
				BoundingBox.CODEC.fieldOf("exit").forGetter(Link::exit),
				Direction.Axis.CODEC.fieldOf("exit_axis").forGetter(Link::exitAxis)
		).apply(i, Link::new));
	}

	/** The portal blocks of a ruined portal that has been lit. */
	private record Gate(ResourceKey<Level> dimension, BoundingBox portal) {
		static final Codec<Gate> CODEC = RecordCodecBuilder.create(i -> i.group(
				ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Gate::dimension),
				BoundingBox.CODEC.fieldOf("portal").forGetter(Gate::portal)
		).apply(i, Gate::new));
	}

	private static final Codec<PortalLinks> CODEC = RecordCodecBuilder.create(i -> i.group(
			Link.CODEC.listOf().fieldOf("links").forGetter(data -> data.links),
			Gate.CODEC.listOf().optionalFieldOf("opened", List.of()).forGetter(data -> data.opened)
	).apply(i, PortalLinks::new));

	/** No data fixer: Fabric API and NeoForge both allow null for mods' own data. */
	public static final SavedDataType<PortalLinks> TYPE = type(TravelRework.id("portal_links"));
	/** Where worlds from before the mod was renamed have it. Only read, never written. */
	public static final SavedDataType<PortalLinks> OLD_TYPE = type(TravelRework.oldId("portal_links"));

	private final List<Link> links;
	private final List<Gate> opened;

	private PortalLinks(List<Link> links, List<Gate> opened) {
		this.links = new ArrayList<>(links);
		this.opened = new ArrayList<>(opened);
	}

	private static SavedDataType<PortalLinks> type(Identifier id) {
		return new SavedDataType<>(id, () -> new PortalLinks(List.of(), List.of()), CODEC, null);
	}

	public static PortalLinks of(MinecraftServer server) {
		return of(server.getDataStorage());
	}

	public static PortalLinks of(SavedDataStorage storage) {
		if (storage.get(TYPE) == null) {
			PortalLinks old = storage.get(OLD_TYPE);
			if (old != null) {
				PortalLinks copy = new PortalLinks(old.links, old.opened);
				copy.setDirty();
				storage.set(TYPE, copy);
			}
		}
		return storage.computeIfAbsent(TYPE);
	}

	/** The link of the portal here, if it has one. */
	public @Nullable Link from(ResourceKey<Level> dimension, BoundingBox portal) {
		for (Link link : links) {
			if (link.dimension() == dimension && link.area().intersects(portal)) {
				return link;
			}
		}
		return null;
	}

	/** Whether a linked portal, or the exit of one, had exactly these portal blocks. */
	public boolean hasPortal(ResourceKey<Level> dimension, BoundingBox portal) {
		return links.stream().anyMatch(link ->
				(link.dimension() == dimension ? link.area() : link.exit()).equals(portal));
	}

	/** Remembers that this ruined portal has been lit. Returns whether this is the first time. */
	public boolean open(ResourceKey<Level> dimension, BoundingBox portal) {
		if (opened.stream().anyMatch(gate -> gate.dimension() == dimension && gate.portal().intersects(portal))) {
			return false;
		}
		opened.add(new Gate(dimension, portal));
		setDirty();
		return true;
	}

	public void add(Link link) {
		links.add(link);
		setDirty();
	}
}
