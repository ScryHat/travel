package com.scryhat.travelrestrictions.fabric.gametest;

import com.scryhat.travelrestrictions.ElytraRules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Run by {@code ./gradlew :fabric:runClientGametest}: the client learns the server's game rules. */
public class ElytraClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitFor(client -> client.player != null);
			context.runOnClient(client -> {
				client.player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
				client.player.startFallFlying();
			});
			// On joining: the defaults. Before the server's values arrive, the client blocks nothing.
			waitForBlocked(context, true, false, false);

			world.getServer().runCommand("gamerule travelrestrictions:elytra_riptide false");
			waitForBlocked(context, true, true, false);
			world.getServer().runCommand("gamerule travelrestrictions:elytra_rockets true");
			world.getServer().runCommand("gamerule travelrestrictions:elytra_wind_charges false");
			waitForBlocked(context, false, true, true);
		}
	}

	private static void waitForBlocked(ClientGameTestContext context, boolean rocket, boolean riptide,
			boolean windCharge) {
		context.waitFor(client -> {
			// The server doesn't know about the Elytra, so keep the client gliding.
			client.player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
			client.player.startFallFlying();
			return ElytraRules.blocksRocket(client.level, client.player) == rocket
					&& ElytraRules.blocksRiptide(client.level, client.player) == riptide
					&& ElytraRules.blocksWindCharge(client.level, client.player) == windCharge;
		});
	}
}
