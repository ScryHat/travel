package com.scryhat.travelrework.fabric.gametest;

import static com.scryhat.travelrework.fabric.gametest.ElytraGameTests.withRule;

import com.mojang.authlib.GameProfile;
import com.scryhat.travelrework.GateOpening;
import com.scryhat.travelrework.NetherPortals;
import com.scryhat.travelrework.PortalLinks;
import com.scryhat.travelrework.PortalLinks.Link;
import com.scryhat.travelrework.RuinedPortalFrames;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where Nether portals can be lit and where they lead. All portals here are 2x3 and wide along x; positions are
 * their lowest, westernmost portal block. Each test finishes within a tick, as game rules are shared.
 */
public class NetherPortalGameTests {
	private static final BlockPos PORTAL = new BlockPos(2, 2, 3);

	@GameTest
	public void defaults(GameTestHelper helper) {
		helper.assertValueEqual(NetherPortals.LIT_ANYWHERE.defaultValue(), false, "lit anywhere default");
		helper.assertValueEqual(NetherPortals.EXITS_MOVE.defaultValue(), false, "exits move default");
		helper.assertValueEqual(helper.getLevel().dimension(), Level.OVERWORLD, "dimension the tests run in");
		helper.succeed();
	}

	@GameTest
	public void litOnlyAtRuinedPortals(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos portal = helper.absolutePos(PORTAL);
		buildFrame(level, portal);
		helper.assertFalse(light(level, portal), "lit away from ruined portals");
		withRule(helper, NetherPortals.LIT_ANYWHERE, true,
				() -> helper.assertTrue(light(level, portal), "not lit with the game rule on"));
		breakPortal(level, portal);
		buildFrame(level, portal);
		helper.assertFalse(light(level, portal), "lit again with the game rule off");
		addRuin(level, portal);
		helper.assertTrue(light(level, portal), "not lit at a ruined portal");
		breakPortal(level, portal);
		helper.succeed();
	}

	@GameTest
	public void exitStaysWhereItWas(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel();
		ServerLevel nether = nether(helper);
		BlockPos portal = helper.absolutePos(PORTAL);
		addRuin(overworld, portal);
		buildFrame(overworld, portal);
		helper.assertTrue(light(overworld, portal), "not lit at a ruined portal");

		TeleportTransition first = enter(overworld, portal);
		helper.assertValueEqual(first.newLevel().dimension(), Level.NETHER, "destination");
		Link link = PortalLinks.of(overworld.getServer()).from(Level.OVERWORLD, new BoundingBox(portal));
		helper.assertTrue(link != null, "exit not saved");
		BlockPos exit = NetherPortals.rectangle(link).minCorner;
		helper.assertTrue(link.exitAxis() == Direction.Axis.X, "exit should face the same way");
		assertPortal(helper, nether, exit);

		// A portal closer to where vanilla looks, which it would now use.
		BlockPos decoy = new BlockPos(Math.floorDiv(portal.getX(), 8), exit.getY() + 8, Math.floorDiv(portal.getZ(), 8));
		withRule(helper, NetherPortals.LIT_ANYWHERE, true, () -> {
			buildFrame(nether, decoy);
			helper.assertTrue(light(nether, decoy), "decoy not lit");
		});
		helper.assertValueEqual(enter(overworld, portal).position(), first.position(), "position with another portal around");

		// Both ends destroyed, the exit's place filled in, the Overworld end relit one block over.
		breakPortal(nether, exit);
		for (BlockPos pos : BlockPos.betweenClosed(exit.offset(-1, -1, 0), exit.offset(2, 3, 0))) {
			nether.setBlockAndUpdate(pos, Blocks.NETHERRACK.defaultBlockState());
		}
		nether.setBlockAndUpdate(exit, Blocks.LAVA.defaultBlockState());
		breakPortal(overworld, portal);
		buildFrame(overworld, portal.east());
		helper.assertFalse(light(overworld, portal.east()), "relit next to the original frame");
		withRule(helper, NetherPortals.LIT_ANYWHERE, true,
				() -> helper.assertTrue(light(overworld, portal.east()), "Overworld portal not relit"));
		TeleportTransition again = enter(overworld, portal.east());
		assertPortal(helper, nether, exit);
		helper.assertTrue(again.position().distanceTo(first.position()) < 2, "led to " + again.position());

		// A broken exit can also be relit from the Nether side, but a portal elsewhere can't be lit.
		nether.setBlockAndUpdate(exit.below(), Blocks.AIR.defaultBlockState());
		helper.assertFalse(nether.getBlockState(exit).is(Blocks.NETHER_PORTAL), "exit should be out");
		nether.setBlockAndUpdate(exit.below(), Blocks.OBSIDIAN.defaultBlockState());
		helper.assertTrue(light(nether, exit), "exit not relit from the Nether");
		breakPortal(nether, decoy);
		buildFrame(nether, decoy);
		helper.assertFalse(light(nether, decoy), "lit elsewhere in the Nether");

		// With the game rule on, vanilla picks an exit, but the saved one is kept for when it's off again.
		breakPortal(nether, exit);
		withRule(helper, NetherPortals.EXITS_MOVE, true, () -> enter(overworld, portal.east()));
		helper.assertTrue(PortalLinks.of(overworld.getServer()).from(Level.OVERWORLD, new BoundingBox(portal)) == link,
				"saved exit changed");
		breakPortal(overworld, portal.east());
		helper.succeed();
	}

	/** Lit with flint and steel, clicking the bottom of the frame or its side: different paths in vanilla. */
	@GameTest
	public void refusalMessage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos portal = helper.absolutePos(PORTAL);
		List<String> messages = new ArrayList<>();
		ServerPlayer player = playerSeeing(level, messages);
		try {
			player.setPos(portal.getX() + 1, portal.getY(), portal.getZ() + 2);
			buildFrame(level, portal);
			useFlintAndSteel(player, portal.below(), Direction.UP);
			helper.assertValueEqual(messages, List.of("message.travelrework.portal_refused"), "from below");
			level.setBlockAndUpdate(portal, Blocks.AIR.defaultBlockState());
			messages.clear();
			useFlintAndSteel(player, portal.offset(-1, 1, 0), Direction.EAST);
			helper.assertValueEqual(messages, List.of("message.travelrework.portal_refused"), "from the side");
			messages.clear();

			addRuin(level, portal.above());
			light(level, portal);
			helper.assertValueEqual(messages, List.of("message.travelrework.portal_refused.ruin"), "in a ruin");
			messages.clear();

			player.setPos(portal.getX() + 30, portal.getY(), portal.getZ());
			light(level, portal);
			helper.assertValueEqual(messages, List.of(), "from far away");
			player.setPos(portal.getX() + 1, portal.getY(), portal.getZ() + 2);
			addRuin(level, portal);
			helper.assertTrue(light(level, portal), "not lit at a ruined portal");
			helper.assertValueEqual(messages, List.of(), "when it lights");
			breakPortal(level, portal);
		} finally {
			level.getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** Plays once per ruined portal, to the end, and leaves everything as it was. */
	@GameTest(maxTicks = 300)
	public void firstOpening(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos portal = helper.absolutePos(PORTAL);
		List<GateOpening> openings = ((GateOpening.Stage) level).travelrework$openings();
		List<String> messages = new ArrayList<>();
		ServerPlayer player = playerSeeing(level, messages);
		player.setPos(portal.getX() + 1, portal.getY(), portal.getZ() + 2);
		Entity pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PORTAL.offset(0, 0, 2));

		// Other tests light ruined portals too, but take theirs out again within the tick, which ends the show.
		int before = openings.size();
		addRuin(level, portal);
		buildFrame(level, portal);
		helper.assertTrue(light(level, portal), "not lit at a ruined portal");
		helper.assertValueEqual(openings.size(), before + 1, "openings after lighting");
		breakPortal(level, portal);
		buildFrame(level, portal);
		helper.assertTrue(light(level, portal), "not relit");
		helper.assertValueEqual(openings.size(), before + 1, "openings after relighting");

		helper.runAfterDelay(5, () -> {
			// The player may also see refusals from the tests next to this one.
			helper.assertValueEqual(Collections.frequency(messages, "message.travelrework.gate_opened"), 1,
					"opening messages");
			helper.assertValueEqual(openings.size(), 1, "openings while it plays");
		});
		helper.runAfterDelay(GateOpening.DURATION + 10, () -> {
			level.getServer().getPlayerList().remove(player);
			helper.assertTrue(openings.isEmpty(), "still playing");
			helper.assertTrue(Collections.frequency(messages, "message.travelrework.gate_opened") >= 4,
					"the message should stay until the end");
			assertPortal(helper, level, portal);
			helper.assertTrue(pig.isAlive() && !pig.isOnFire(), "lightning hurt something");
			breakPortal(level, portal);
			helper.succeed();
		});
	}

	private static void useFlintAndSteel(ServerPlayer player, BlockPos clicked, Direction face) {
		ItemStack stack = new ItemStack(Items.FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked), face, clicked, false)));
	}

	/** A player on the server whose messages above the hotbar are added to the list, by translation key. */
	private static ServerPlayer playerSeeing(ServerLevel level, List<String> messages) {
		CommonListenerCookie cookie =
				CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "portal-tester"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public void sendOverlayMessage(Component message) {
				messages.add(((TranslatableContents) message.getContents()).getKey());
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	/** The same rules the other way around. */
	@GameTest
	public void netherRuinedPortalKeepsItsExit(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel();
		ServerLevel nether = nether(helper);
		BlockPos portal = netherPos(helper, 2000);
		buildFrame(nether, portal);
		helper.assertFalse(light(nether, portal), "lit away from ruined portals");
		addRuin(nether, portal);
		helper.assertTrue(light(nether, portal), "not lit at a ruined portal");

		TeleportTransition first = enter(nether, portal);
		helper.assertValueEqual(first.newLevel().dimension(), Level.OVERWORLD, "destination");
		Link link = PortalLinks.of(overworld.getServer()).from(Level.NETHER, new BoundingBox(portal));
		helper.assertTrue(link != null, "exit not saved");
		BlockPos exit = NetherPortals.rectangle(link).minCorner;
		assertPortal(helper, overworld, exit);

		// A portal exactly where vanilla looks first, the exit's place filled in.
		BlockPos decoy = new BlockPos(portal.getX() * 8, portal.getY(), portal.getZ() * 8);
		helper.assertTrue(Math.abs(decoy.getY() - exit.getY()) > 5, "decoy would overlap the exit at " + exit);
		withRule(helper, NetherPortals.LIT_ANYWHERE, true, () -> {
			buildFrame(overworld, decoy);
			helper.assertTrue(light(overworld, decoy), "decoy not lit");
		});
		breakPortal(overworld, exit);
		for (BlockPos pos : BlockPos.betweenClosed(exit.offset(-1, -1, 0), exit.offset(2, 3, 0))) {
			overworld.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		}
		breakPortal(nether, portal);
		buildFrame(nether, portal);
		helper.assertTrue(light(nether, portal), "not relit");
		helper.assertValueEqual(enter(nether, portal).position(), first.position(), "position after rebuilding");
		assertPortal(helper, overworld, exit);
		helper.succeed();
	}

	/** The game may build an Overworld portal anywhere when coming from the Nether. It leads back, and can be relit. */
	@GameTest
	public void portalMadeByTheGameLeadsBack(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel();
		ServerLevel nether = nether(helper);
		BlockPos start = netherPos(helper, 1000);
		buildFrame(nether, start);
		withRule(helper, NetherPortals.LIT_ANYWHERE, true, () -> helper.assertTrue(light(nether, start), "not lit"));

		TeleportTransition out = enter(nether, start);
		helper.assertValueEqual(out.newLevel().dimension(), Level.OVERWORLD, "destination");
		BlockPos made = BlockPos.containing(out.position());
		while (overworld.getBlockState(made.west()).is(Blocks.NETHER_PORTAL)) {
			made = made.west();
		}
		assertPortal(helper, overworld, made);

		overworld.setBlockAndUpdate(made.below(), Blocks.AIR.defaultBlockState());
		overworld.setBlockAndUpdate(made.below(), Blocks.OBSIDIAN.defaultBlockState());
		helper.assertTrue(light(overworld, made), "portal made by the game not relit");
		enter(overworld, made);
		Link link = PortalLinks.of(overworld.getServer()).from(Level.OVERWORLD, new BoundingBox(made));
		helper.assertTrue(link != null && NetherPortals.rectangle(link).minCorner.equals(start), "should lead back");
		helper.succeed();
	}

	@GameTest
	public void linksAreSaved(GameTestHelper helper) throws IOException {
		ServerLevel level = helper.getLevel();
		Link link = new Link(Level.OVERWORLD, new BoundingBox(0, 60, 0, 5, 70, 5), new BoundingBox(-3, 40, 7, -3, 43, 9), Direction.Axis.Z);
		Path folder = Files.createTempDirectory("portal-links");
		try (SavedDataStorage storage = storage(folder, level)) {
			storage.computeIfAbsent(PortalLinks.TYPE).add(link);
			helper.assertTrue(storage.computeIfAbsent(PortalLinks.TYPE).open(Level.NETHER, link.exit()), "already open");
			storage.saveAndJoin();
		}
		try (SavedDataStorage storage = storage(folder, level)) {
			PortalLinks loaded = storage.get(PortalLinks.TYPE);
			helper.assertTrue(loaded != null, "nothing loaded");
			helper.assertValueEqual(loaded.from(Level.OVERWORLD, new BoundingBox(5, 70, 5, 6, 72, 5)), link, "loaded link");
			helper.assertTrue(loaded.from(Level.OVERWORLD, new BoundingBox(6, 60, 0, 7, 62, 0)) == null, "matched next to it");
			helper.assertFalse(loaded.open(Level.NETHER, link.exit()), "forgot that it was opened");
			helper.assertTrue(loaded.from(Level.NETHER, link.area()) == null, "matched in the other dimension");
		}
		helper.succeed();
	}

	@GameTest
	public void linksFromBeforeTheRename(GameTestHelper helper) throws IOException {
		ServerLevel level = helper.getLevel();
		Link link = new Link(Level.OVERWORLD, new BoundingBox(0, 60, 0, 1, 62, 0), new BoundingBox(3, 40, 7, 4, 42, 7), Direction.Axis.X);
		Path folder = Files.createTempDirectory("old-portal-links");
		try (SavedDataStorage storage = storage(folder, level)) {
			storage.computeIfAbsent(PortalLinks.OLD_TYPE).add(link);
			storage.computeIfAbsent(PortalLinks.OLD_TYPE).open(Level.OVERWORLD, link.area());
			storage.saveAndJoin();
		}
		helper.assertTrue(Files.exists(folder.resolve("travelrestrictions/portal_links.dat")), "not where 0.2.0 saved it");
		try (SavedDataStorage storage = storage(folder, level)) {
			PortalLinks.of(storage);
			storage.saveAndJoin();
		}
		try (SavedDataStorage storage = storage(folder, level)) {
			PortalLinks loaded = storage.get(PortalLinks.TYPE);
			helper.assertTrue(loaded != null, "not saved under the new ID");
			helper.assertValueEqual(loaded.from(Level.OVERWORLD, link.area()), link, "carried over link");
			helper.assertFalse(loaded.open(Level.OVERWORLD, link.area()), "forgot that it was opened");
		}
		helper.succeed();
	}

	private static SavedDataStorage storage(Path folder, ServerLevel level) {
		return new SavedDataStorage(folder, DataFixers.getDataFixer(), level.registryAccess());
	}

	private static ServerLevel nether(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		helper.assertTrue(nether != null, "no Nether on this server");
		return nether;
	}

	/** Away from other tests, and from earlier runs: the world is kept, but tests run somewhere else each time. */
	private static BlockPos netherPos(GameTestHelper helper, int offset) {
		BlockPos test = helper.absolutePos(BlockPos.ZERO);
		return new BlockPos(Math.floorDiv(test.getX(), 8) + offset, 60, Math.floorDiv(test.getZ(), 8) + offset);
	}

	private static void buildFrame(ServerLevel level, BlockPos portal) {
		for (BlockPos pos : BlockPos.betweenClosed(portal.offset(-1, -1, 0), portal.offset(2, 3, 0))) {
			boolean inside = BoundingBox.fromCorners(portal, portal.offset(1, 2, 0)).isInside(pos);
			level.setBlockAndUpdate(pos, (inside ? Blocks.AIR : Blocks.OBSIDIAN).defaultBlockState());
		}
	}

	private static void breakPortal(ServerLevel level, BlockPos portal) {
		for (BlockPos pos : BlockPos.betweenClosed(portal.offset(-1, -1, 0), portal.offset(2, 3, 0))) {
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		}
	}

	/** Puts fire in the frame, as flint and steel does. Leaves the frame empty if that doesn't light it. */
	private static boolean light(ServerLevel level, BlockPos portal) {
		level.setBlockAndUpdate(portal, Blocks.FIRE.defaultBlockState());
		if (level.getBlockState(portal).is(Blocks.NETHER_PORTAL)) {
			return true;
		}
		level.setBlockAndUpdate(portal, Blocks.AIR.defaultBlockState());
		return false;
	}

	private static TeleportTransition enter(ServerLevel level, BlockPos portal) {
		Entity pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		pig.setPos(portal.getX() + 1, portal.getY(), portal.getZ() + 0.5);
		return ((NetherPortalBlock) Blocks.NETHER_PORTAL).getPortalDestination(level, pig, portal);
	}

	private static void assertPortal(GameTestHelper helper, ServerLevel level, BlockPos portal) {
		for (BlockPos pos : BlockPos.betweenClosed(portal.offset(-1, -1, 0), portal.offset(2, 3, 0))) {
			boolean inside = BoundingBox.fromCorners(portal, portal.offset(1, 2, 0)).isInside(pos);
			Block expected = inside ? Blocks.NETHER_PORTAL : Blocks.OBSIDIAN;
			helper.assertTrue(level.getBlockState(pos).is(expected),
					level.getBlockState(pos) + " instead of " + expected + " at " + pos + " in " + level.dimension());
		}
	}

	/** Every ruined portal of the game, placed every way it can be: its remains fit the frame, and only that lights. */
	@GameTest
	public void originalFrames(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(BlockPos.ZERO).above(60);
		List<Identifier> designs = level.getStructureTemplateManager().listTemplates()
				.filter(id -> id.getNamespace().equals("minecraft") && id.getPath().startsWith("ruined_portal/")).distinct().toList();
		helper.assertValueEqual(designs.size(), 13, "ruined portal designs");
		for (Identifier design : designs) {
			for (Rotation rotation : Rotation.values()) {
				for (Mirror mirror : new Mirror[] {Mirror.NONE, Mirror.FRONT_BACK}) {
					checkDesign(helper, piece(level, design, origin, rotation, mirror), design + " " + rotation + " " + mirror);
				}
			}
		}
		helper.succeed();
	}

	private static void checkDesign(GameTestHelper helper, RuinedPortalPiece piece, String what) {
		ServerLevel level = helper.getLevel();
		StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(piece.placeSettings().getRotation())
				.setMirror(piece.placeSettings().getMirror()).setRotationPivot(piece.placeSettings().getRotationPivot());
		piece.template().placeInWorld(level, piece.templatePosition(), piece.templatePosition(), settings,
				level.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		addRuin(level, piece);

		List<BoundingBox> frames = RuinedPortalFrames.of(piece);
		helper.assertFalse(frames.isEmpty(), what + ": unknown");
		for (BoundingBox frame : frames) {
			int left = 0;
			for (BlockPos pos : around(frame)) {
				boolean obsidian = level.getBlockState(pos).is(Blocks.OBSIDIAN);
				helper.assertFalse(obsidian && frame.isInside(pos), what + ": obsidian inside the frame at " + pos);
				left += obsidian ? 1 : 0;
			}
			helper.assertTrue(left >= 5, what + ": only " + left + " obsidian left of the frame");
		}
		for (BoundingBox frame : frames) {
			repair(level, frame);
			helper.assertTrue(light(level, corner(frame)), what + ": repaired but not lit");
			helper.assertTrue(level.getBlockState(new BlockPos(frame.maxX(), frame.maxY(), frame.maxZ()))
					.is(Blocks.NETHER_PORTAL), what + ": not all lit");
			clear(level, frame);
		}
		BoundingBox wide = frames.getFirst().getXSpan() > 1
				? frames.getFirst().inflatedBy(1, 0, 0) : frames.getFirst().inflatedBy(0, 0, 1);
		for (BoundingBox other : List.of(wide, frames.getLast().moved(0, 1, 0))) {
			repair(level, other);
			helper.assertFalse(light(level, corner(other)), what + ": lit in another frame");
			clear(level, other);
		}
		clear(level, piece.getBoundingBox());
	}

	/** A ruined portal as world generation makes it: aged, partly gone and wherever it fits. */
	@GameTest
	public void generatedRuinedPortal(GameTestHelper helper) {
		ServerLevel nether = nether(helper);
		Holder<Structure> structure = nether.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(BuiltinStructures.RUINED_PORTAL_NETHER);
		ChunkPos chunk = ChunkPos.containing(netherPos(helper, 4000));
		var chunks = nether.getChunkSource();
		StructureStart start = structure.value().generate(structure, nether.dimension(), nether.registryAccess(),
				chunks.getGenerator(), chunks.getGenerator().getBiomeSource(),
				chunks.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build()),
				chunks.randomState(), nether.getStructureTemplateManager(), helper.getLevel().getRandom().nextLong(), chunk,
				nether, biome -> true);
		RuinedPortalPiece piece = (RuinedPortalPiece) start.getPieces().getFirst();
		piece.getBoundingBox().intersectingChunks().forEach(near -> nether.getChunk(near.x(), near.z()));
		start.placeInChunk(nether, nether.structureManager(), chunks.getGenerator(), nether.getRandom(),
				piece.getBoundingBox(), chunk);
		addRuin(nether, piece);
		BoundingBox frame = RuinedPortalFrames.of(piece).getFirst();
		int left = 0;
		for (BlockPos pos : around(frame)) {
			BlockState state = nether.getBlockState(pos);
			left += !frame.isInside(pos) && (state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)) ? 1 : 0;
		}
		helper.assertTrue(left >= 5, "only " + left + " obsidian around " + frame);
		repair(nether, frame);
		helper.assertTrue(light(nether, corner(frame)), "repaired but not lit at " + frame);
		clear(nether, frame);
		helper.succeed();
	}

	private static BlockPos corner(BoundingBox box) {
		return new BlockPos(box.minX(), box.minY(), box.minZ());
	}

	/** The portal blocks and their frame. */
	private static Iterable<BlockPos> around(BoundingBox portal) {
		BoundingBox whole = portal.getXSpan() > 1 ? portal.inflatedBy(1, 1, 0) : portal.inflatedBy(0, 1, 1);
		return BlockPos.betweenClosed(corner(whole), new BlockPos(whole.maxX(), whole.maxY(), whole.maxZ()));
	}

	private static void repair(ServerLevel level, BoundingBox portal) {
		for (BlockPos pos : around(portal)) {
			level.setBlockAndUpdate(pos, (portal.isInside(pos) ? Blocks.AIR : Blocks.OBSIDIAN).defaultBlockState());
		}
	}

	private static void clear(ServerLevel level, BoundingBox box) {
		for (BlockPos pos : around(box)) {
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	private static RuinedPortalPiece piece(ServerLevel level, Identifier design, BlockPos pos, Rotation rotation, Mirror mirror) {
		StructureTemplate template = level.getStructureTemplateManager().getOrEmpty(design);
		return new RuinedPortalPiece(level.registryAccess(), level.getStructureTemplateManager(), pos,
				RuinedPortalPiece.VerticalPlacement.ON_LAND_SURFACE,
				new RuinedPortalPiece.Properties(false, 0, false, false, false, false), design, template, rotation, mirror,
				new BlockPos(template.getSize().getX() / 2, 0, template.getSize().getZ() / 2));
	}

	/** Records a ruined portal whose original portal was here, as world generation would, without its blocks. */
	private static void addRuin(ServerLevel level, BlockPos portal) {
		RuinedPortalPiece piece = piece(level, Identifier.withDefaultNamespace("ruined_portal/portal_1"), portal,
				Rotation.CLOCKWISE_90, Mirror.NONE);
		BoundingBox frame = RuinedPortalFrames.of(piece).getFirst();
		piece.move(portal.getX() - frame.minX(), portal.getY() - frame.minY(), portal.getZ() - frame.minZ());
		addRuin(level, piece);
	}

	private static void addRuin(ServerLevel level, RuinedPortalPiece piece) {
		Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getOrThrow(BuiltinStructures.RUINED_PORTAL_SWAMP).value();
		ChunkPos chunk = ChunkPos.containing(piece.templatePosition());
		level.getChunk(chunk.x(), chunk.z()).setStartForStructure(structure,
				new StructureStart(structure, chunk, 0, new PiecesContainer(List.of(piece))));
		piece.getBoundingBox().intersectingChunks().forEach(near ->
				level.getChunk(near.x(), near.z()).addReferenceForStructure(structure, chunk.pack()));
	}
}
