package com.scryhat.travelrestrictions;

import com.scryhat.travelrestrictions.PortalLinks.Link;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where Nether portals can be lit, and where they lead. Only the server decides either, so clients don't need to
 * know these rules. A portal's box is its portal blocks, without the frame.
 */
public final class NetherPortals {
	/** Portals can be lit anywhere, not just by repairing ruined portals. */
	public static final GameRule<Boolean> LIT_ANYWHERE = ElytraRules.rule(false);
	/** Exits can change, as in vanilla: a portal leads to whichever portal is closest, or a new one. */
	public static final GameRule<Boolean> EXITS_MOVE = ElytraRules.rule(false);

	/** How close to the portal players have to be to see why it didn't light. */
	private static final double MESSAGE_RANGE = 16;

	private NetherPortals() {
	}

	/** Each loader calls this when its game rule registry is open. */
	public static void register(BiConsumer<Identifier, GameRule<Boolean>> registry) {
		registry.accept(TravelRestrictions.id("nether_portals_anywhere"), LIT_ANYWHERE);
		registry.accept(TravelRestrictions.id("nether_exits_move"), EXITS_MOVE);
	}

	/**
	 * Whether a portal can be lit here: if it's a ruined portal's original frame, or exactly where a linked portal
	 * has been before, so that both ends of a trip can be relit if they break.
	 */
	public static boolean canLight(ServerLevel level, BoundingBox portal) {
		return level.getGameRules().get(LIT_ANYWHERE) || isRuinedPortal(level, portal)
				|| PortalLinks.of(level.getServer()).hasPortal(level.dimension(), portal);
	}

	/** Called when fire has lit a portal. */
	public static void onLit(ServerLevel level, BoundingBox portal) {
		if (isRuinedPortal(level, portal) && PortalLinks.of(level.getServer()).open(level.dimension(), portal)) {
			GateOpening.start(level, portal);
		}
	}

	/** Tells players nearby that a complete frame didn't light. Not just whoever lit it: fire has many sources. */
	public static void showRefusal(ServerLevel level, BoundingBox portal) {
		Component message = refusal(level, portal);
		Vec3 center = AABB.of(portal).getCenter();
		for (ServerPlayer player : level.getPlayers(near -> near.position().closerThan(center, MESSAGE_RANGE))) {
			player.sendOverlayMessage(message);
		}
	}

	private static Component refusal(ServerLevel level, BoundingBox portal) {
		boolean inRuin = BlockPos.betweenClosedStream(min(portal), max(portal)).anyMatch(pos ->
				level.structureManager().getStructureWithPieceAt(pos, StructureTags.RUINED_PORTAL) != null);
		// With the English text as a fallback for clients without the mod.
		return (inRuin
				? Component.translatableWithFallback("message.travelrestrictions.portal_refused.ruin",
						"The old gate rejects this shape. Raise it as it once stood.")
				: Component.translatableWithFallback("message.travelrestrictions.portal_refused",
						"Nothing answers. Only the ruined gates remember the way."))
				.withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
	}

	/** The saved exit of the portal at this position, or null if vanilla should pick one. */
	public static @Nullable Link savedExit(ServerLevel from, ServerLevel to, BlockPos entry) {
		if (!isTrip(from, to)) {
			return null;
		}
		BoundingBox portal = portalAt(from, entry);
		Link link = PortalLinks.of(from.getServer())
				.from(from.dimension(), portal != null ? portal : new BoundingBox(entry));
		return link != null && to.getWorldBorder().isWithinBounds(min(link.exit())) ? link : null;
	}

	/** Links the portals at both ends of a trip whose exit vanilla picked, each unless it already has an exit. */
	public static void saveExits(ServerLevel from, BlockPos entry, ServerLevel to, BlockPos exit) {
		if (isTrip(from, to)) {
			link(from, entry, to, exit);
			link(to, exit, from, entry);
		}
	}

	private static boolean isTrip(ServerLevel from, ServerLevel to) {
		return !from.getGameRules().get(EXITS_MOVE)
				&& (from.dimension() == Level.OVERWORLD && to.dimension() == Level.NETHER
				|| from.dimension() == Level.NETHER && to.dimension() == Level.OVERWORLD);
	}

	/**
	 * Saves an Overworld portal's exit, or that of a repaired ruined portal in the Nether. Other Nether portals are
	 * exits themselves, often shared by several Overworld portals, so vanilla picks the way back.
	 */
	private static void link(ServerLevel level, BlockPos pos, ServerLevel exitLevel, BlockPos exitPos) {
		BoundingBox portal = portalAt(level, pos);
		BoundingBox exit = portalAt(exitLevel, exitPos);
		PortalLinks links = PortalLinks.of(level.getServer());
		if (portal == null || exit == null || links.from(level.dimension(), portal) != null) {
			return;
		}
		if (level.dimension() == Level.NETHER && !isRuinedPortal(level, portal)) {
			return;
		}
		links.add(new Link(level.dimension(), portal, exit,
				exitLevel.getBlockState(exitPos).getValue(NetherPortalBlock.AXIS)));
	}

	public static BlockUtil.FoundRectangle rectangle(Link link) {
		BoundingBox box = link.exit();
		int width = link.exitAxis() == Direction.Axis.X ? box.getXSpan() : box.getZSpan();
		return new BlockUtil.FoundRectangle(min(box), width, box.getYSpan());
	}

	public static boolean isExitIntact(ServerLevel level, Link link) {
		BlockState portal = portalState(link);
		return BlockPos.betweenClosedStream(min(link.exit()), max(link.exit())).allMatch(pos -> level.getBlockState(pos) == portal);
	}

	/** Puts a broken exit back where it was. Whatever is in the way is broken and drops its items. */
	public static void rebuildExit(ServerLevel level, Link link) {
		BoundingBox inside = link.exit();
		BoundingBox whole = link.exitAxis() == Direction.Axis.X ? inside.inflatedBy(1, 1, 0) : inside.inflatedBy(0, 1, 1);

		for (BlockPos pos : BlockPos.betweenClosed(min(whole), max(whole))) {
			boolean keep = !inside.isInside(pos) && PortalShape.FRAME.test(level.getBlockState(pos));
			if (!keep) {
				level.destroyBlock(pos, true);
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(min(whole), max(whole))) {
			if (!inside.isInside(pos) && !PortalShape.FRAME.test(level.getBlockState(pos))) {
				level.setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
			}
		}
		// The flags vanilla lights portals with: no neighbour updates, or the first block would break for lack of others.
		for (BlockPos pos : BlockPos.betweenClosed(min(inside), max(inside))) {
			level.setBlock(pos, portalState(link), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		// Otherwise the drops would go through the portal.
		level.getEntitiesOfClass(ItemEntity.class, AABB.of(whole).inflate(1)).forEach(ItemEntity::setPortalCooldown);
	}

	private static BlockState portalState(Link link) {
		return Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, link.exitAxis());
	}

	private static @Nullable BoundingBox portalAt(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.NETHER_PORTAL)) {
			return null;
		}
		Direction.Axis axis = state.getValue(NetherPortalBlock.AXIS);
		BlockUtil.FoundRectangle found = BlockUtil.getLargestRectangleAround(pos, axis, PortalShape.MAX_WIDTH,
				Direction.Axis.Y, PortalShape.MAX_HEIGHT, other -> level.getBlockState(other) == state);
		return BoundingBox.fromCorners(found.minCorner,
				found.minCorner.relative(axis, found.axis1Size - 1).above(found.axis2Size - 1));
	}

	/** Whether this is a ruined portal's original frame. Those not from the game itself count as a whole. */
	private static boolean isRuinedPortal(ServerLevel level, BoundingBox portal) {
		BlockPos corner = min(portal);
		StructureStart ruin = level.structureManager().getStructureWithPieceAt(corner, StructureTags.RUINED_PORTAL);
		if (ruin == null) {
			return false;
		}
		for (StructurePiece piece : ruin.getPieces()) {
			List<BoundingBox> frames = RuinedPortalFrames.of(piece);
			if (frames.isEmpty() ? piece.getBoundingBox().isInside(corner) : frames.contains(portal)) {
				return true;
			}
		}
		return false;
	}

	private static BlockPos min(BoundingBox box) {
		return new BlockPos(box.minX(), box.minY(), box.minZ());
	}

	private static BlockPos max(BoundingBox box) {
		return new BlockPos(box.maxX(), box.maxY(), box.maxZ());
	}
}
