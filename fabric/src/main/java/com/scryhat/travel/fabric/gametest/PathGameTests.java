package com.scryhat.travel.fabric.gametest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.scryhat.travel.PathSpeeds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /travel path} and the speed it gives. All tests share the world's settings, so each uses blocks of its own
 * and removes them within the tick.
 */
public class PathGameTests {
	private static final Vec3 DOWN = new Vec3(0, -0.1, 0);

	@GameTest
	public void commands(GameTestHelper helper) {
		String none = "No blocks have a path speed. Add one with /travel path set <block> <percent>";
		helper.assertValueEqual(run(helper, "list"), List.of(none), "list of nothing");
		run(helper, "set minecraft:stone_bricks 30");
		run(helper, "set gravel 5");
		helper.assertValueEqual(run(helper, "set minecraft:gravel 20"),
				List.of("Players now walk 20% faster on Gravel (minecraft:gravel)"), "answer to set");
		helper.assertValueEqual(run(helper, "list"), List.of("Players walk faster on:\nGravel (minecraft:gravel): 20%"
				+ "\nStone Bricks (minecraft:stone_bricks): 30%"), "list");

		// Refused, and changes nothing.
		run(helper, "set minecraft:gravel 0");
		run(helper, "set minecraft:gravel 1001");
		run(helper, "set minecraft:no_such_block 10");
		helper.assertValueEqual(run(helper, "remove minecraft:dirt"),
				List.of("Dirt (minecraft:dirt) has no path speed"), "answer to a wrong remove");
		helper.assertValueEqual(speeds(helper).all(), Map.of(Identifier.withDefaultNamespace("gravel"), 20,
				Identifier.withDefaultNamespace("stone_bricks"), 30), "settings");

		helper.assertValueEqual(run(helper, "remove minecraft:gravel"),
				List.of("Players now walk at normal speed on Gravel (minecraft:gravel)"), "answer to remove");
		run(helper, "remove minecraft:stone_bricks");
		helper.assertValueEqual(run(helper, "list"), List.of(none), "list after removing all");
		helper.succeed();
	}

	/** Settings are for operators, like game rules. */
	@GameTest
	public void playersCannotUseCommands(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		MinecraftServer server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "travel path set minecraft:clay 50");
		helper.assertFalse(speeds(helper).all().containsKey(Identifier.withDefaultNamespace("clay")), "set by a player");
		leave(player);
		helper.succeed();
	}

	@GameTest
	public void saved(GameTestHelper helper) {
		Codec<PathSpeeds> codec = PathSpeeds.TYPE.codec();
		PathSpeeds speeds = PathSpeeds.TYPE.constructor().get();
		speeds.set(Identifier.withDefaultNamespace("dirt_path"), 40);
		// Of a mod that isn't installed.
		speeds.set(Identifier.fromNamespaceAndPath("gone", "road"), 60);
		PathSpeeds loaded = codec.parse(JsonOps.INSTANCE,
				codec.encodeStart(JsonOps.INSTANCE, speeds).getOrThrow()).getOrThrow();
		helper.assertValueEqual(loaded.all(), speeds.all(), "speeds after saving and loading");
		// Can still be changed after loading.
		loaded.remove(Identifier.fromNamespaceAndPath("gone", "road"));
		helper.assertValueEqual(loaded.all().size(), 1, "speeds left");
		helper.succeed();
	}

	@GameTest
	public void speedFollowsTheBlock(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		run(helper, "set minecraft:dirt_path 50");
		run(helper, "set minecraft:moss_carpet 200");

		stand(helper, player, Blocks.DIRT_PATH, 15 / 16.0);
		assertSpeed(helper, player, 1.5, "on a path");
		player.setSprinting(true);
		assertSpeed(helper, player, 1.5 * 1.3, "sprinting on a path");
		player.setSprinting(false);

		// In a jump it stays, even over another block, until the player lands.
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.OAK_PLANKS);
		player.setOnGround(false);
		PathSpeeds.update(player);
		assertSpeed(helper, player, 1.5, "jumping off a path");
		stand(helper, player, Blocks.OAK_PLANKS, 1);
		assertSpeed(helper, player, 1, "on planks");

		// Straight from one to another, and on a thin block, where the one below must not count.
		stand(helper, player, Blocks.DIRT_PATH, 15 / 16.0);
		stand(helper, player, Blocks.MOSS_CARPET, 1 / 16.0);
		assertSpeed(helper, player, 3, "on carpet");

		player.getAbilities().flying = true;
		PathSpeeds.update(player);
		assertSpeed(helper, player, 1, "flying");
		player.getAbilities().flying = false;

		// Changes apply at once to players who are standing there.
		PathSpeeds.update(player);
		run(helper, "set minecraft:moss_carpet 100");
		PathSpeeds.update(player);
		assertSpeed(helper, player, 2, "after changing the carpet's speed");
		run(helper, "remove minecraft:moss_carpet");
		PathSpeeds.update(player);
		assertSpeed(helper, player, 1, "after removing the carpet's speed");

		run(helper, "remove minecraft:dirt_path");
		leave(player);
		helper.succeed();
	}

	private static void stand(GameTestHelper helper, ServerPlayer player, Block block, double height) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, block);
		player.setPos(helper.absoluteVec(new Vec3(1.5, 1 + height, 1.5)));
		player.setOnGroundWithMovement(true, DOWN);
		PathSpeeds.update(player);
	}

	private static void assertSpeed(GameTestHelper helper, ServerPlayer player, double factor, String when) {
		double actual = player.getAttributeValue(Attributes.MOVEMENT_SPEED)
				/ player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		helper.assertTrue(Math.abs(actual - factor) < 1e-4, "speed " + when + " is " + actual + ", not " + factor);
	}

	private static PathSpeeds speeds(GameTestHelper helper) {
		return PathSpeeds.of(helper.getLevel().getServer());
	}

	/** Runs {@code /travel path ...} as the server and returns what it answers. */
	private static List<String> run(GameTestHelper helper, String command) {
		List<String> answers = new ArrayList<>();
		CommandSource listener = new CommandSource() {
			@Override
			public void sendSystemMessage(Component message) {
				answers.add(message.getString());
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		MinecraftServer server = helper.getLevel().getServer();
		CommandSourceStack source = server.createCommandSourceStack().withSource(listener);
		server.getCommands().performPrefixedCommand(source, "travel path " + command);
		return answers;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}
}
