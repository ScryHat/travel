package com.scryhat.travel.fabric.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Really walks over blocks and measures it: the client moves the player, with the speed the server gives. */
public class PathClientGameTests implements FabricClientGameTest {
	private static final int TICKS = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitFor(client -> client.player != null);
			world.getServer().runCommand("gamemode adventure @a");
			world.getServer().runCommand("travel path set minecraft:dirt_path 50");
			world.getServer().runCommand("travel path set minecraft:gravel 100");

			double normal = walk(context, world, "minecraft:stone");
			expect("dirt path", walk(context, world, "minecraft:dirt_path") / normal, 1.5);
			expect("gravel", walk(context, world, "minecraft:gravel") / normal, 2);
			context.takeScreenshot("path-speed");
			world.getServer().runCommand("travel path remove minecraft:gravel");
			expect("gravel after removing it", walk(context, world, "minecraft:gravel") / normal, 1);

			// Longer than the walk that is measured, and then shorter.
			world.getServer().runCommand("travel path delay minecraft:dirt_path 10");
			expect("dirt path during the delay", walk(context, world, "minecraft:dirt_path") / normal, 1);
			world.getServer().runCommand("travel path delay minecraft:dirt_path 0.5");
			world.getServer().runCommand("travel path duration minecraft:dirt_path 10");
			expect("dirt path after the delay", walk(context, world, "minecraft:dirt_path") / normal, 1.5);
			expect("stone after leaving the path", walk(context, world, "minecraft:stone") / normal, 1.5);
		}
	}

	/** How far the player walks on a road of this block, once at full speed. */
	private static double walk(ClientGameTestContext context, TestSingleplayerContext world, String block) {
		world.getServer().runCommand("fill -1 198 -1 1 198 60 minecraft:stone");
		world.getServer().runCommand("fill -1 199 -1 1 199 60 " + block);
		world.getServer().runCommand("tp @a 0.5 200 0.5 0 20");
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(20);
		double start = context.computeOnClient(client -> client.player.getZ());
		context.waitTicks(TICKS);
		double distance = context.computeOnClient(client -> client.player.getZ()) - start;
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(10);
		return distance;
	}

	private static void expect(String road, double actual, double expected) {
		if (Math.abs(actual - expected) > 0.02) {
			throw new AssertionError("Walking on " + road + " is " + actual + " times as fast, not " + expected);
		}
	}
}
